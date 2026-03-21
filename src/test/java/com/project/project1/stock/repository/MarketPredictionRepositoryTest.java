package com.project.project1.stock.repository;

import com.project.project1.stock.domain.MarketPrediction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
class MarketPredictionRepositoryTest {

    @Autowired
    private MarketPredictionRepository predictionRepository;

    @BeforeEach
    void setUp() {
        predictionRepository.deleteAll();

        predictionRepository.save(MarketPrediction.builder()
                .predictionDate(LocalDate.of(2026, 3, 20))
                .analysisPrompt("프롬프트1")
                .predictionResult("예측1")
                .inputTokens(10000)
                .outputTokens(3000)
                .build());

        predictionRepository.save(MarketPrediction.builder()
                .predictionDate(LocalDate.of(2026, 3, 21))
                .analysisPrompt("프롬프트2")
                .predictionResult("예측2")
                .inputTokens(12000)
                .outputTokens(3500)
                .build());
    }

    @Test
    @DisplayName("날짜로 예측 조회")
    void findByPredictionDate() {
        Optional<MarketPrediction> result = predictionRepository
                .findByPredictionDate(LocalDate.of(2026, 3, 20));
        assertTrue(result.isPresent());
        assertEquals("예측1", result.get().getPredictionResult());
    }

    @Test
    @DisplayName("예측 이력 최신순 조회")
    void findAllOrderByDesc() {
        List<MarketPrediction> result = predictionRepository.findAllByOrderByPredictionDateDesc();
        assertEquals(2, result.size());
        assertEquals(LocalDate.of(2026, 3, 21), result.get(0).getPredictionDate());
    }

    @Test
    @DisplayName("입력 토큰 합계")
    void sumInputTokens() {
        Long sum = predictionRepository.sumInputTokens();
        assertEquals(22000L, sum); // 10000 + 12000
    }

    @Test
    @DisplayName("출력 토큰 합계")
    void sumOutputTokens() {
        Long sum = predictionRepository.sumOutputTokens();
        assertEquals(6500L, sum); // 3000 + 3500
    }

    @Test
    @DisplayName("데이터 없을 때 토큰 합계는 0")
    void sumTokensWhenEmpty() {
        predictionRepository.deleteAll();
        assertEquals(0L, predictionRepository.sumInputTokens());
        assertEquals(0L, predictionRepository.sumOutputTokens());
    }
}
