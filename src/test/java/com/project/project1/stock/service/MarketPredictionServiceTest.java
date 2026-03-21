package com.project.project1.stock.service;

import com.project.project1.stock.domain.MarketPrediction;
import com.project.project1.stock.repository.MarketPredictionRepository;
import com.project.project1.stock.repository.StockDailyRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MarketPredictionServiceTest {

    @Mock
    private StockDailyRepository stockDailyRepository;

    @Mock
    private MarketPredictionRepository marketPredictionRepository;

    @InjectMocks
    private MarketPredictionService predictionService;

    @Test
    @DisplayName("데이터 부족 시 예측 불가")
    void predictNextDay_notEnoughData() {
        ReflectionTestUtils.setField(predictionService, "targetStocks", "005930");
        ReflectionTestUtils.setField(predictionService, "minDataDays", 60);
        ReflectionTestUtils.setField(predictionService, "claudeApiKey", "YOUR_CLAUDE_API_KEY");

        when(marketPredictionRepository.findByPredictionDate(any())).thenReturn(Optional.empty());
        when(stockDailyRepository.countByStockCode("005930")).thenReturn(30L); // 60 미만

        Optional<MarketPrediction> result = predictionService.predictNextDay();

        assertTrue(result.isEmpty());
        verify(marketPredictionRepository, never()).save(any());
    }

    @Test
    @DisplayName("이미 예측이 존재하면 기존 예측 반환")
    void predictNextDay_alreadyExists() {
        ReflectionTestUtils.setField(predictionService, "targetStocks", "005930");

        MarketPrediction existing = MarketPrediction.builder()
                .predictionDate(LocalDate.now().plusDays(1))
                .predictionResult("기존 예측")
                .build();

        when(marketPredictionRepository.findByPredictionDate(any())).thenReturn(Optional.of(existing));

        Optional<MarketPrediction> result = predictionService.predictNextDay();

        assertTrue(result.isPresent());
        assertEquals("기존 예측", result.get().getPredictionResult());
    }

    @Test
    @DisplayName("Claude API 키 미설정 시 예측 불가")
    void predictNextDay_noApiKey() {
        ReflectionTestUtils.setField(predictionService, "targetStocks", "005930");
        ReflectionTestUtils.setField(predictionService, "minDataDays", 60);
        ReflectionTestUtils.setField(predictionService, "claudeApiKey", "YOUR_CLAUDE_API_KEY");
        ReflectionTestUtils.setField(predictionService, "client", null);

        when(marketPredictionRepository.findByPredictionDate(any())).thenReturn(Optional.empty());
        when(stockDailyRepository.countByStockCode("005930")).thenReturn(100L); // 충분한 데이터

        Optional<MarketPrediction> result = predictionService.predictNextDay();

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("토큰 사용량 통계 계산")
    void getTokenUsage() {
        ReflectionTestUtils.setField(predictionService, "targetStocks", "005930");

        when(marketPredictionRepository.sumInputTokens()).thenReturn(100000L);
        when(marketPredictionRepository.sumOutputTokens()).thenReturn(20000L);
        when(marketPredictionRepository.count()).thenReturn(10L);

        Map<String, Object> usage = predictionService.getTokenUsage();

        assertEquals(10L, usage.get("totalPredictions"));
        assertEquals(100000L, usage.get("totalInputTokens"));
        assertEquals(20000L, usage.get("totalOutputTokens"));
        assertNotNull(usage.get("estimatedCostUSD"));
        assertNotNull(usage.get("estimatedCostKRW"));
    }

    @Test
    @DisplayName("토큰 사용량 비용 계산 정확성 (Opus 기준)")
    void getTokenUsage_costCalculation() {
        ReflectionTestUtils.setField(predictionService, "targetStocks", "005930");

        // 1M input tokens, 100K output tokens
        when(marketPredictionRepository.sumInputTokens()).thenReturn(1000000L);
        when(marketPredictionRepository.sumOutputTokens()).thenReturn(100000L);
        when(marketPredictionRepository.count()).thenReturn(50L);

        Map<String, Object> usage = predictionService.getTokenUsage();

        // Input cost: 1M * $15/M = $15
        // Output cost: 100K * $75/M = $7.5
        // Total: $22.5
        double costUSD = ((Number) usage.get("estimatedCostUSD")).doubleValue();
        assertEquals(22.5, costUSD, 0.01);
    }
}
