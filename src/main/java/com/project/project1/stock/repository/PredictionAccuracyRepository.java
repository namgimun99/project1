package com.project.project1.stock.repository;

import com.project.project1.stock.domain.PredictionAccuracy;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;

public interface PredictionAccuracyRepository extends JpaRepository<PredictionAccuracy, Long> {

    List<PredictionAccuracy> findByPredictionDateOrderByStockCodeAsc(LocalDate date);

    @Query("SELECT COUNT(a) FROM PredictionAccuracy a WHERE a.directionCorrect = true")
    Long countCorrectPredictions();

    @Query("SELECT COUNT(a) FROM PredictionAccuracy a")
    Long countTotalPredictions();

    @Query("SELECT AVG(ABS(a.errorRate)) FROM PredictionAccuracy a")
    Double averageErrorRate();

    List<PredictionAccuracy> findAllByOrderByPredictionDateDescStockCodeAsc();

    boolean existsByPredictionDate(LocalDate date);
}
