package com.project.project1.stock.repository;

import com.project.project1.stock.domain.MarketPrediction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MarketPredictionRepository extends JpaRepository<MarketPrediction, Long> {

    Optional<MarketPrediction> findByPredictionDate(LocalDate date);

    List<MarketPrediction> findAllByOrderByPredictionDateDesc();

    @Query("SELECT COALESCE(SUM(p.inputTokens), 0) FROM MarketPrediction p")
    Long sumInputTokens();

    @Query("SELECT COALESCE(SUM(p.outputTokens), 0) FROM MarketPrediction p")
    Long sumOutputTokens();
}
