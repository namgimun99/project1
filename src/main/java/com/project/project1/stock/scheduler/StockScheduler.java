package com.project.project1.stock.scheduler;

import com.project.project1.stock.domain.CollectionTime;
import com.project.project1.stock.service.MarketPredictionService;
import com.project.project1.stock.service.PredictionEvaluationService;
import com.project.project1.stock.service.StockCollectionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class StockScheduler {

    private final StockCollectionService collectionService;
    private final MarketPredictionService predictionService;
    private final PredictionEvaluationService evaluationService;

    /**
     * 오전 9:00 (KST, 평일) - 시가 수집 + 전일 예측 정확도 평가
     */
    @Scheduled(cron = "0 0 9 * * MON-FRI", zone = "Asia/Seoul")
    public void collectMorningData() {
        log.info("=== [스케줄러] 오전 9시 작업 시작 ===");

        // 1. 전일 예측 정확도 평가
        try {
            var accuracyResults = evaluationService.evaluateYesterdayPrediction();
            log.info("전일 예측 평가 완료: {} 종목", accuracyResults.size());
        } catch (Exception e) {
            log.error("예측 평가 실패: {}", e.getMessage(), e);
        }

        // 2. 오전 시가 수집
        try {
            var data = collectionService.collectAll(CollectionTime.MORNING_9AM);
            log.info("오전 데이터 수집 완료: {} 건", data.size());
        } catch (Exception e) {
            log.error("오전 데이터 수집 실패: {}", e.getMessage(), e);
        }

        log.info("=== [스케줄러] 오전 9시 작업 종료 ===");
    }

    /**
     * 오후 3:30 (KST, 평일) - 종가 수집 + 다음날 예측
     */
    @Scheduled(cron = "0 30 15 * * MON-FRI", zone = "Asia/Seoul")
    public void collectAfternoonData() {
        log.info("=== [스케줄러] 오후 3시 30분 작업 시작 ===");

        // 1. 오후 종가 수집
        try {
            var data = collectionService.collectAll(CollectionTime.AFTERNOON_330PM);
            log.info("오후 데이터 수집 완료: {} 건", data.size());
        } catch (Exception e) {
            log.error("오후 데이터 수집 실패: {}", e.getMessage(), e);
        }

        // 2. 다음날 시장 예측
        try {
            var prediction = predictionService.predictNextDay();
            prediction.ifPresent(p -> log.info("내일({}) 시장 예측 완료", p.getPredictionDate()));
        } catch (Exception e) {
            log.error("시장 예측 실패: {}", e.getMessage(), e);
        }

        log.info("=== [스케줄러] 오후 3시 30분 작업 종료 ===");
    }
}
