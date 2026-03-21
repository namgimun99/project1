package com.project.project1.stock.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class MarketPredictionTest {

    @Test
    @DisplayName("MarketPrediction 빌더로 엔티티 생성")
    void buildMarketPrediction() {
        MarketPrediction prediction = MarketPrediction.builder()
                .predictionDate(LocalDate.of(2026, 3, 21))
                .analysisPrompt("테스트 프롬프트")
                .predictionResult("삼성전자 상승 예측")
                .inputTokens(13000)
                .outputTokens(4000)
                .build();

        assertEquals(LocalDate.of(2026, 3, 21), prediction.getPredictionDate());
        assertEquals("테스트 프롬프트", prediction.getAnalysisPrompt());
        assertEquals("삼성전자 상승 예측", prediction.getPredictionResult());
        assertEquals(13000, prediction.getInputTokens());
        assertEquals(4000, prediction.getOutputTokens());
    }
}
