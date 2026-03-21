package com.project.project1.stock.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class PredictionAccuracyTest {

    @Test
    @DisplayName("PredictionAccuracy 빌더로 엔티티 생성")
    void buildPredictionAccuracy() {
        PredictionAccuracy accuracy = PredictionAccuracy.builder()
                .predictionDate(LocalDate.of(2026, 3, 20))
                .stockCode("005930")
                .stockName("삼성전자")
                .predictedDirection("상승")
                .predictedPrice(73000L)
                .actualClosePrice(73500L)
                .errorRate(new BigDecimal("-0.68"))
                .directionCorrect(true)
                .build();

        assertEquals("005930", accuracy.getStockCode());
        assertEquals("상승", accuracy.getPredictedDirection());
        assertEquals(73000L, accuracy.getPredictedPrice());
        assertEquals(73500L, accuracy.getActualClosePrice());
        assertTrue(accuracy.getDirectionCorrect());
        assertEquals(new BigDecimal("-0.68"), accuracy.getErrorRate());
    }
}
