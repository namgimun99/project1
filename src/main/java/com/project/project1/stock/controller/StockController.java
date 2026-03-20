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
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/stock")
@RequiredArgsConstructor
public class StockController {

    private final StockDailyRepository stockDailyRepository;
    private final MarketPredictionRepository marketPredictionRepository;
    private final PredictionAccuracyRepository predictionAccuracyRepository;
    private final StockCollectionService collectionService;
    private final MarketPredictionService predictionService;
    private final PredictionEvaluationService evaluationService;

    // 특정 날짜 전체 종목 데이터
    @GetMapping("/daily")
    public ResponseEntity<List<StockDaily>> getDailyByDate(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(stockDailyRepository.findByTradeDateOrderByStockCodeAsc(date));
    }

    // 종목별 기간 데이터
    @GetMapping("/daily/{stockCode}")
    public ResponseEntity<List<StockDaily>> getDailyByStock(
            @PathVariable String stockCode,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(
                stockDailyRepository.findByStockCodeAndTradeDateBetweenOrderByTradeDateAsc(stockCode, from, to));
    }

    // 최신 예측 결과
    @GetMapping("/prediction/latest")
    public ResponseEntity<MarketPrediction> getLatestPrediction() {
        List<MarketPrediction> all = marketPredictionRepository.findAllByOrderByPredictionDateDesc();
        if (all.isEmpty()) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(all.get(0));
    }

    // 예측 이력
    @GetMapping("/prediction/history")
    public ResponseEntity<List<MarketPrediction>> getPredictionHistory() {
        return ResponseEntity.ok(marketPredictionRepository.findAllByOrderByPredictionDateDesc());
    }

    // 예측 정확도 통계
    @GetMapping("/accuracy/stats")
    public ResponseEntity<Map<String, Object>> getAccuracyStats() {
        return ResponseEntity.ok(evaluationService.getAccuracyStats());
    }

    // 특정 날짜 예측 정확도 상세
    @GetMapping("/accuracy/{date}")
    public ResponseEntity<List<PredictionAccuracy>> getAccuracyByDate(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(predictionAccuracyRepository.findByPredictionDateOrderByStockCodeAsc(date));
    }

    // 전체 정확도 이력
    @GetMapping("/accuracy/history")
    public ResponseEntity<List<PredictionAccuracy>> getAccuracyHistory() {
        return ResponseEntity.ok(predictionAccuracyRepository.findAllByOrderByPredictionDateDescStockCodeAsc());
    }

    // 토큰 사용량
    @GetMapping("/token-usage")
    public ResponseEntity<Map<String, Object>> getTokenUsage() {
        return ResponseEntity.ok(predictionService.getTokenUsage());
    }

    // 수동 수집 트리거
    @PostMapping("/collect/manual")
    public ResponseEntity<Map<String, Object>> manualCollect() {
        var morningData = collectionService.collectAll(CollectionTime.MORNING_9AM);
        return ResponseEntity.ok(Map.of(
                "message", "수동 수집 완료",
                "collectedCount", morningData.size()));
    }

    // 수동 예측 트리거
    @PostMapping("/predict/manual")
    public ResponseEntity<?> manualPredict() {
        return predictionService.predictNextDay()
                .map(p -> ResponseEntity.ok(Map.of(
                        "message", "예측 완료",
                        "predictionDate", p.getPredictionDate().toString(),
                        "inputTokens", p.getInputTokens(),
                        "outputTokens", p.getOutputTokens())))
                .orElse(ResponseEntity.ok(Map.of(
                        "message", "예측 불가 (데이터 부족 또는 API 키 미설정)")));
    }

    // 수동 평가 트리거
    @PostMapping("/evaluate/manual")
    public ResponseEntity<Map<String, Object>> manualEvaluate() {
        var results = evaluationService.evaluateYesterdayPrediction();
        return ResponseEntity.ok(Map.of(
                "message", "평가 완료",
                "evaluatedCount", results.size()));
    }
}
