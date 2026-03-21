package com.project.project1.stock.controller;

import com.project.project1.stock.domain.CollectionTime;
import com.project.project1.stock.domain.MarketPrediction;
import com.project.project1.stock.domain.PredictionAccuracy;
import com.project.project1.stock.domain.StockDaily;
import com.project.project1.stock.repository.MarketPredictionRepository;
import com.project.project1.stock.repository.PredictionAccuracyRepository;
import com.project.project1.stock.repository.StockDailyRepository;
import com.project.project1.stock.service.MarketPredictionService;
import com.project.project1.stock.service.PredictionEvaluationService;
import com.project.project1.stock.service.StockCollectionService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.bean.MockBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

@WebMvcTest(StockController.class)
class StockControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private StockDailyRepository stockDailyRepository;

    @MockBean
    private MarketPredictionRepository marketPredictionRepository;

    @MockBean
    private PredictionAccuracyRepository predictionAccuracyRepository;

    @MockBean
    private StockCollectionService collectionService;

    @MockBean
    private MarketPredictionService predictionService;

    @MockBean
    private PredictionEvaluationService evaluationService;

    @Test
    @WithMockUser
    @DisplayName("GET /api/stock/daily - 날짜별 데이터 조회")
    void getDailyByDate() throws Exception {
        StockDaily stock = StockDaily.builder()
                .stockCode("005930").stockName("삼성전자")
                .tradeDate(LocalDate.of(2026, 3, 20))
                .openPrice(72000L).closePrice(73000L).highPrice(73500L).lowPrice(71500L)
                .volume(15000000L).tradingValue(1095000000000L)
                .changeRate(new BigDecimal("1.39"))
                .collectionTime(CollectionTime.AFTERNOON_330PM)
                .build();

        when(stockDailyRepository.findByTradeDateOrderByStockCodeAsc(LocalDate.of(2026, 3, 20)))
                .thenReturn(List.of(stock));

        mockMvc.perform(get("/api/stock/daily").param("date", "2026-03-20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].stockCode").value("005930"))
                .andExpect(jsonPath("$[0].stockName").value("삼성전자"))
                .andExpect(jsonPath("$[0].closePrice").value(73000));
    }

    @Test
    @WithMockUser
    @DisplayName("GET /api/stock/daily/{stockCode} - 종목별 기간 조회")
    void getDailyByStock() throws Exception {
        when(stockDailyRepository.findByStockCodeAndTradeDateBetweenOrderByTradeDateAsc(
                "005930", LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 20)))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/stock/daily/005930")
                        .param("from", "2026-03-01")
                        .param("to", "2026-03-20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    @WithMockUser
    @DisplayName("GET /api/stock/prediction/latest - 예측 없을 때 204")
    void getLatestPrediction_empty() throws Exception {
        when(marketPredictionRepository.findAllByOrderByPredictionDateDesc())
                .thenReturn(List.of());

        mockMvc.perform(get("/api/stock/prediction/latest"))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser
    @DisplayName("GET /api/stock/prediction/latest - 예측 있을 때 200")
    void getLatestPrediction_exists() throws Exception {
        MarketPrediction prediction = MarketPrediction.builder()
                .predictionDate(LocalDate.of(2026, 3, 21))
                .predictionResult("삼성전자 상승 예측")
                .inputTokens(13000)
                .outputTokens(4000)
                .build();

        when(marketPredictionRepository.findAllByOrderByPredictionDateDesc())
                .thenReturn(List.of(prediction));

        mockMvc.perform(get("/api/stock/prediction/latest"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.predictionDate").value("2026-03-21"))
                .andExpect(jsonPath("$.predictionResult").value("삼성전자 상승 예측"))
                .andExpect(jsonPath("$.inputTokens").value(13000));
    }

    @Test
    @WithMockUser
    @DisplayName("GET /api/stock/accuracy/stats - 통계 조회")
    void getAccuracyStats() throws Exception {
        when(evaluationService.getAccuracyStats()).thenReturn(Map.of(
                "totalEvaluations", 20L,
                "correctDirections", 15L,
                "directionAccuracyRate", 75.0,
                "averageErrorRate", 2.5
        ));

        mockMvc.perform(get("/api/stock/accuracy/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalEvaluations").value(20))
                .andExpect(jsonPath("$.directionAccuracyRate").value(75.0));
    }

    @Test
    @WithMockUser
    @DisplayName("GET /api/stock/token-usage - 토큰 사용량 조회")
    void getTokenUsage() throws Exception {
        when(predictionService.getTokenUsage()).thenReturn(Map.of(
                "totalPredictions", 10L,
                "totalInputTokens", 130000L,
                "totalOutputTokens", 40000L,
                "estimatedCostUSD", 4.95,
                "estimatedCostKRW", 6930L
        ));

        mockMvc.perform(get("/api/stock/token-usage"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPredictions").value(10))
                .andExpect(jsonPath("$.estimatedCostUSD").value(4.95));
    }

    @Test
    @WithMockUser
    @DisplayName("POST /api/stock/collect/manual - 수동 수집")
    void manualCollect() throws Exception {
        when(collectionService.collectAll(CollectionTime.MORNING_9AM))
                .thenReturn(List.of(StockDaily.builder().build()));

        mockMvc.perform(post("/api/stock/collect/manual").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("수동 수집 완료"))
                .andExpect(jsonPath("$.collectedCount").value(1));
    }

    @Test
    @WithMockUser
    @DisplayName("POST /api/stock/predict/manual - 수동 예측 (데이터 부족)")
    void manualPredict_notEnoughData() throws Exception {
        when(predictionService.predictNextDay()).thenReturn(Optional.empty());

        mockMvc.perform(post("/api/stock/predict/manual").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("예측 불가 (데이터 부족 또는 API 키 미설정)"));
    }

    @Test
    @DisplayName("인증 없이 접근 시 401/403")
    void unauthorized() throws Exception {
        mockMvc.perform(get("/api/stock/daily").param("date", "2026-03-20"))
                .andExpect(status().isUnauthorized());
    }
}
