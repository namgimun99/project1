package com.project.project1.stock.service;

import com.project.project1.stock.domain.CollectionTime;
import com.project.project1.stock.domain.MarketPrediction;
import com.project.project1.stock.domain.PredictionAccuracy;
import com.project.project1.stock.domain.StockDaily;
import com.project.project1.stock.repository.MarketPredictionRepository;
import com.project.project1.stock.repository.PredictionAccuracyRepository;
import com.project.project1.stock.repository.StockDailyRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PredictionEvaluationServiceTest {

    @Mock
    private MarketPredictionRepository marketPredictionRepository;

    @Mock
    private StockDailyRepository stockDailyRepository;

    @Mock
    private PredictionAccuracyRepository predictionAccuracyRepository;

    @InjectMocks
    private PredictionEvaluationService evaluationService;

    @Test
    @DisplayName("예측이 없는 경우 빈 리스트 반환")
    void evaluateYesterday_noPrediction() {
        when(predictionAccuracyRepository.existsByPredictionDate(any())).thenReturn(false);
        when(marketPredictionRepository.findByPredictionDate(any())).thenReturn(Optional.empty());

        List<PredictionAccuracy> result = evaluationService.evaluateYesterdayPrediction();

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("이미 평가된 경우 기존 결과 반환")
    void evaluateYesterday_alreadyEvaluated() {
        when(predictionAccuracyRepository.existsByPredictionDate(any())).thenReturn(true);

        PredictionAccuracy existing = PredictionAccuracy.builder()
                .stockCode("005930").predictedDirection("상승").build();
        when(predictionAccuracyRepository.findByPredictionDateOrderByStockCodeAsc(any()))
                .thenReturn(List.of(existing));

        List<PredictionAccuracy> result = evaluationService.evaluateYesterdayPrediction();

        assertEquals(1, result.size());
        verify(predictionAccuracyRepository, never()).save(any());
    }

    @Test
    @DisplayName("실제 데이터가 없는 경우 빈 리스트 반환")
    void evaluateYesterday_noActualData() {
        when(predictionAccuracyRepository.existsByPredictionDate(any())).thenReturn(false);

        MarketPrediction prediction = MarketPrediction.builder()
                .predictionResult("005930 삼성전자 상승 73,000원")
                .build();
        when(marketPredictionRepository.findByPredictionDate(any())).thenReturn(Optional.of(prediction));
        when(stockDailyRepository.findByTradeDateOrderByStockCodeAsc(any())).thenReturn(Collections.emptyList());

        List<PredictionAccuracy> result = evaluationService.evaluateYesterdayPrediction();

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("예측 텍스트 파싱 및 정확도 평가")
    void evaluateYesterday_parsesAndEvaluates() {
        when(predictionAccuracyRepository.existsByPredictionDate(any())).thenReturn(false);

        String predictionText = """
                ## 종목별 예측

                005930 삼성전자: 상승 예상, 예측가 73,000원
                000660 SK하이닉스: 하락 예상, 예측가 180,000원
                """;

        MarketPrediction prediction = MarketPrediction.builder()
                .predictionResult(predictionText).build();
        when(marketPredictionRepository.findByPredictionDate(any())).thenReturn(Optional.of(prediction));

        List<StockDaily> actualData = List.of(
                StockDaily.builder()
                        .stockCode("005930").stockName("삼성전자")
                        .closePrice(73500L).changeRate(new BigDecimal("2.1"))
                        .collectionTime(CollectionTime.AFTERNOON_330PM)
                        .tradeDate(LocalDate.now().minusDays(1))
                        .openPrice(72000L).highPrice(74000L).lowPrice(71500L).volume(15000000L)
                        .build(),
                StockDaily.builder()
                        .stockCode("000660").stockName("SK하이닉스")
                        .closePrice(178000L).changeRate(new BigDecimal("-1.1"))
                        .collectionTime(CollectionTime.AFTERNOON_330PM)
                        .tradeDate(LocalDate.now().minusDays(1))
                        .openPrice(180000L).highPrice(181000L).lowPrice(177000L).volume(5000000L)
                        .build()
        );
        when(stockDailyRepository.findByTradeDateOrderByStockCodeAsc(any())).thenReturn(actualData);

        when(predictionAccuracyRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        List<PredictionAccuracy> result = evaluationService.evaluateYesterdayPrediction();

        assertEquals(2, result.size());

        // 삼성전자: 상승 예측, 실제 +2.1% → 방향 적중
        PredictionAccuracy samsung = result.stream()
                .filter(a -> "005930".equals(a.getStockCode())).findFirst().orElseThrow();
        assertEquals("상승", samsung.getPredictedDirection());
        assertEquals(73000L, samsung.getPredictedPrice());
        assertEquals(73500L, samsung.getActualClosePrice());
        assertTrue(samsung.getDirectionCorrect());

        // SK하이닉스: 하락 예측, 실제 -1.1% → 방향 적중
        PredictionAccuracy sk = result.stream()
                .filter(a -> "000660".equals(a.getStockCode())).findFirst().orElseThrow();
        assertEquals("하락", sk.getPredictedDirection());
        assertTrue(sk.getDirectionCorrect());
    }

    @Test
    @DisplayName("정확도 통계 계산")
    void getAccuracyStats() {
        when(predictionAccuracyRepository.countCorrectPredictions()).thenReturn(15L);
        when(predictionAccuracyRepository.countTotalPredictions()).thenReturn(20L);
        when(predictionAccuracyRepository.averageErrorRate()).thenReturn(2.5);

        Map<String, Object> stats = evaluationService.getAccuracyStats();

        assertEquals(20L, stats.get("totalEvaluations"));
        assertEquals(15L, stats.get("correctDirections"));
        assertEquals(75.0, stats.get("directionAccuracyRate"));
        assertEquals(2.5, stats.get("averageErrorRate"));
    }

    @Test
    @DisplayName("데이터 없을 때 통계 기본값")
    void getAccuracyStats_empty() {
        when(predictionAccuracyRepository.countCorrectPredictions()).thenReturn(0L);
        when(predictionAccuracyRepository.countTotalPredictions()).thenReturn(0L);
        when(predictionAccuracyRepository.averageErrorRate()).thenReturn(null);

        Map<String, Object> stats = evaluationService.getAccuracyStats();

        assertEquals(0L, stats.get("totalEvaluations"));
        assertEquals(0, stats.get("directionAccuracyRate"));
        assertEquals(0, stats.get("averageErrorRate"));
    }
}
