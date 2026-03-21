package com.project.project1.stock.scheduler;

import com.project.project1.stock.domain.CollectionTime;
import com.project.project1.stock.domain.MarketPrediction;
import com.project.project1.stock.domain.StockDaily;
import com.project.project1.stock.service.MarketPredictionService;
import com.project.project1.stock.service.PredictionEvaluationService;
import com.project.project1.stock.service.StockCollectionService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StockSchedulerTest {

    @Mock
    private StockCollectionService collectionService;

    @Mock
    private MarketPredictionService predictionService;

    @Mock
    private PredictionEvaluationService evaluationService;

    @InjectMocks
    private StockScheduler scheduler;

    @Test
    @DisplayName("오전 9시 작업: 평가 + 수집 호출")
    void collectMorningData() {
        when(evaluationService.evaluateYesterdayPrediction()).thenReturn(Collections.emptyList());
        when(collectionService.collectAll(CollectionTime.MORNING_9AM)).thenReturn(List.of());

        scheduler.collectMorningData();

        verify(evaluationService).evaluateYesterdayPrediction();
        verify(collectionService).collectAll(CollectionTime.MORNING_9AM);
    }

    @Test
    @DisplayName("오후 3시30분 작업: 수집 + 예측 호출")
    void collectAfternoonData() {
        when(collectionService.collectAll(CollectionTime.AFTERNOON_330PM)).thenReturn(List.of());
        when(predictionService.predictNextDay()).thenReturn(Optional.empty());

        scheduler.collectAfternoonData();

        verify(collectionService).collectAll(CollectionTime.AFTERNOON_330PM);
        verify(predictionService).predictNextDay();
    }

    @Test
    @DisplayName("오전 작업 중 평가 실패해도 수집은 계속 진행")
    void collectMorning_evaluationFails_collectionContinues() {
        when(evaluationService.evaluateYesterdayPrediction())
                .thenThrow(new RuntimeException("평가 실패"));
        when(collectionService.collectAll(CollectionTime.MORNING_9AM)).thenReturn(List.of());

        scheduler.collectMorningData();

        // 평가는 실패했지만 수집은 호출됨
        verify(collectionService).collectAll(CollectionTime.MORNING_9AM);
    }

    @Test
    @DisplayName("오후 작업 중 수집 실패해도 예측은 계속 진행")
    void collectAfternoon_collectionFails_predictionContinues() {
        when(collectionService.collectAll(CollectionTime.AFTERNOON_330PM))
                .thenThrow(new RuntimeException("수집 실패"));
        when(predictionService.predictNextDay()).thenReturn(Optional.empty());

        scheduler.collectAfternoonData();

        // 수집은 실패했지만 예측은 호출됨
        verify(predictionService).predictNextDay();
    }
}
