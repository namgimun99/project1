package com.project.project1.stock.service;

import com.project.project1.stock.domain.MarketPrediction;
import com.project.project1.stock.domain.PredictionAccuracy;
import com.project.project1.stock.domain.StockDaily;
import com.project.project1.stock.repository.MarketPredictionRepository;
import com.project.project1.stock.repository.PredictionAccuracyRepository;
import com.project.project1.stock.repository.StockDailyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
@Slf4j
public class PredictionEvaluationService {

    private final MarketPredictionRepository marketPredictionRepository;
    private final StockDailyRepository stockDailyRepository;
    private final PredictionAccuracyRepository predictionAccuracyRepository;

    /**
     * 오전 9시에 호출: 전 거래일에 대한 예측이 있었다면,
     * 실제 종가와 비교하여 정확도를 평가합니다.
     */
    @Transactional
    public List<PredictionAccuracy> evaluateYesterdayPrediction() {
        LocalDate yesterday = findLastTradingDay();

        // Already evaluated?
        if (predictionAccuracyRepository.existsByPredictionDate(yesterday)) {
            log.info("Prediction for {} already evaluated", yesterday);
            return predictionAccuracyRepository.findByPredictionDateOrderByStockCodeAsc(yesterday);
        }

        // Find prediction that was made for yesterday
        Optional<MarketPrediction> predictionOpt = marketPredictionRepository.findByPredictionDate(yesterday);
        if (predictionOpt.isEmpty()) {
            log.info("No prediction found for {}", yesterday);
            return Collections.emptyList();
        }

        MarketPrediction prediction = predictionOpt.get();
        String predictionText = prediction.getPredictionResult();

        // Get actual closing data for yesterday
        List<StockDaily> actualData = stockDailyRepository.findByTradeDateOrderByStockCodeAsc(yesterday);
        if (actualData.isEmpty()) {
            log.info("No actual trading data for {} yet", yesterday);
            return Collections.emptyList();
        }

        // Parse predictions from Claude's response and compare with actual data
        Map<String, PredictionInfo> parsedPredictions = parsePredictions(predictionText);
        List<PredictionAccuracy> results = new ArrayList<>();

        // Group actual data by stock code, prefer afternoon data
        Map<String, StockDaily> actualByCode = new LinkedHashMap<>();
        for (StockDaily sd : actualData) {
            if (sd.getCollectionTime() == com.project.project1.stock.domain.CollectionTime.AFTERNOON_330PM) {
                actualByCode.put(sd.getStockCode(), sd);
            } else if (!actualByCode.containsKey(sd.getStockCode())) {
                actualByCode.put(sd.getStockCode(), sd);
            }
        }

        for (var entry : actualByCode.entrySet()) {
            String stockCode = entry.getKey();
            StockDaily actual = entry.getValue();
            PredictionInfo pred = parsedPredictions.get(stockCode);

            if (pred == null) {
                log.debug("No parsed prediction for stock {}", stockCode);
                continue;
            }

            BigDecimal errorRate = BigDecimal.ZERO;
            if (pred.predictedPrice > 0 && actual.getClosePrice() > 0) {
                errorRate = BigDecimal.valueOf(pred.predictedPrice - actual.getClosePrice())
                        .multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(actual.getClosePrice()), 2, RoundingMode.HALF_UP);
            }

            // Check direction correctness
            boolean directionCorrect = evaluateDirection(pred.direction, actual.getChangeRate());

            PredictionAccuracy accuracy = PredictionAccuracy.builder()
                    .predictionDate(yesterday)
                    .stockCode(stockCode)
                    .stockName(actual.getStockName())
                    .predictedDirection(pred.direction)
                    .predictedPrice(pred.predictedPrice)
                    .actualClosePrice(actual.getClosePrice())
                    .errorRate(errorRate)
                    .directionCorrect(directionCorrect)
                    .build();

            results.add(predictionAccuracyRepository.save(accuracy));
        }

        log.info("Evaluated {} stock predictions for {}", results.size(), yesterday);
        return results;
    }

    private LocalDate findLastTradingDay() {
        LocalDate date = LocalDate.now().minusDays(1);
        // Skip weekends
        while (date.getDayOfWeek().getValue() > 5) {
            date = date.minusDays(1);
        }
        return date;
    }

    private boolean evaluateDirection(String predictedDirection, BigDecimal actualChangeRate) {
        if (predictedDirection == null || actualChangeRate == null) return false;

        double change = actualChangeRate.doubleValue();
        return switch (predictedDirection) {
            case "상승" -> change > 0;
            case "하락" -> change < 0;
            case "보합" -> Math.abs(change) < 1.0; // within 1% is considered flat
            default -> false;
        };
    }

    /**
     * Claude의 예측 텍스트에서 종목별 예측가격과 방향을 파싱합니다.
     * Claude의 응답 형식이 일관되지 않을 수 있으므로 여러 패턴을 시도합니다.
     */
    private Map<String, PredictionInfo> parsePredictions(String predictionText) {
        Map<String, PredictionInfo> results = new HashMap<>();
        if (predictionText == null) return results;

        // Pattern: stock code (6 digits) followed by price and direction
        // Try multiple patterns since Claude's format may vary
        String[] lines = predictionText.split("\n");

        // Pattern to find stock codes
        Pattern codePattern = Pattern.compile("(\\d{6})");
        // Pattern to find prices (Korean won format)
        Pattern pricePattern = Pattern.compile("(\\d{1,3}(?:,\\d{3})*|\\d+)\\s*원");
        // Direction patterns
        Pattern directionPattern = Pattern.compile("(상승|하락|보합)");

        String currentCode = null;
        for (String line : lines) {
            Matcher codeMatcher = codePattern.matcher(line);
            if (codeMatcher.find()) {
                String possibleCode = codeMatcher.group(1);
                // Verify it looks like a stock code (common KOSPI codes)
                if (possibleCode.matches("0\\d{5}|[1-9]\\d{5}")) {
                    currentCode = possibleCode;
                }
            }

            if (currentCode != null) {
                PredictionInfo info = results.getOrDefault(currentCode, new PredictionInfo());

                Matcher priceMatcher = pricePattern.matcher(line);
                if (priceMatcher.find()) {
                    String priceStr = priceMatcher.group(1).replace(",", "");
                    try {
                        info.predictedPrice = Long.parseLong(priceStr);
                    } catch (NumberFormatException ignored) {}
                }

                Matcher dirMatcher = directionPattern.matcher(line);
                if (dirMatcher.find()) {
                    info.direction = dirMatcher.group(1);
                }

                if (info.predictedPrice > 0 || info.direction != null) {
                    results.put(currentCode, info);
                }
            }
        }

        return results;
    }

    public Map<String, Object> getAccuracyStats() {
        Long correct = predictionAccuracyRepository.countCorrectPredictions();
        Long total = predictionAccuracyRepository.countTotalPredictions();
        Double avgError = predictionAccuracyRepository.averageErrorRate();

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalEvaluations", total);
        stats.put("correctDirections", correct);
        stats.put("directionAccuracyRate", total > 0 ? Math.round((correct * 100.0 / total) * 100.0) / 100.0 : 0);
        stats.put("averageErrorRate", avgError != null ? Math.round(avgError * 100.0) / 100.0 : 0);
        return stats;
    }

    private static class PredictionInfo {
        long predictedPrice = 0;
        String direction = null;
    }
}
