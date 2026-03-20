package com.project.project1.stock.service;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.models.messages.*;
import com.project.project1.stock.domain.MarketPrediction;
import com.project.project1.stock.domain.StockDaily;
import com.project.project1.stock.repository.MarketPredictionRepository;
import com.project.project1.stock.repository.StockDailyRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class MarketPredictionService {

    private final StockDailyRepository stockDailyRepository;
    private final MarketPredictionRepository marketPredictionRepository;

    @Value("${claude.api.key}")
    private String claudeApiKey;

    @Value("${claude.api.model}")
    private String claudeModel;

    @Value("${claude.prediction.min-data-days}")
    private int minDataDays;

    @Value("${stock.api.target-stocks}")
    private String targetStocks;

    private AnthropicClient client;

    @PostConstruct
    public void init() {
        if (!"YOUR_CLAUDE_API_KEY".equals(claudeApiKey)) {
            this.client = AnthropicOkHttpClient.builder()
                    .apiKey(claudeApiKey)
                    .build();
        }
    }

    @Transactional
    public Optional<MarketPrediction> predictNextDay() {
        LocalDate tomorrow = LocalDate.now().plusDays(1);

        // Check if prediction already exists for tomorrow
        if (marketPredictionRepository.findByPredictionDate(tomorrow).isPresent()) {
            log.info("Prediction for {} already exists", tomorrow);
            return marketPredictionRepository.findByPredictionDate(tomorrow);
        }

        // Check if we have enough data
        String firstStock = targetStocks.split(",")[0].trim();
        long dataCount = stockDailyRepository.countByStockCode(firstStock);
        if (dataCount < minDataDays) {
            log.info("Not enough data for prediction. Have {} days, need {}", dataCount, minDataDays);
            return Optional.empty();
        }

        if (client == null) {
            log.warn("Claude API key not configured. Skipping prediction.");
            return Optional.empty();
        }

        // Build summarized data prompt
        String dataPrompt = buildSummarizedPrompt();

        String systemPrompt = """
                당신은 한국 주식시장 전문 애널리스트입니다.
                제공된 과거 주가 데이터를 분석하여 다음 거래일의 시장 예측을 제공해주세요.

                분석 시 다음을 포함해주세요:
                1. 전체 시장 동향 분석
                2. 종목별 다음날 예측 가격 (종가 기준)
                3. 종목별 예측 방향 (상승/하락/보합)
                4. 신뢰도 (상/중/하)
                5. 주요 근거
                6. 리스크 요인

                ⚠️ 면책: 이 분석은 투자 참고용이며 투자 권유가 아닙니다.
                실제 투자 결정은 본인의 판단과 책임 하에 이루어져야 합니다.
                """;

        try {
            MessageCreateParams params = MessageCreateParams.builder()
                    .model(claudeModel)
                    .maxTokens(4096)
                    .system(SystemPrompt.ofTextBlockParam(TextBlockParam.of(systemPrompt)))
                    .addUserMessage(dataPrompt)
                    .build();

            Message response = client.messages().create(params);

            String predictionText = response.content().stream()
                    .filter(block -> block instanceof ContentBlock.Text)
                    .map(block -> ((ContentBlock.Text) block).text())
                    .collect(Collectors.joining("\n"));

            int inputTokens = (int) response.usage().inputTokens();
            int outputTokens = (int) response.usage().outputTokens();

            MarketPrediction prediction = MarketPrediction.builder()
                    .predictionDate(tomorrow)
                    .analysisPrompt(dataPrompt.substring(0, Math.min(dataPrompt.length(), 5000)))
                    .predictionResult(predictionText)
                    .inputTokens(inputTokens)
                    .outputTokens(outputTokens)
                    .build();

            MarketPrediction saved = marketPredictionRepository.save(prediction);
            log.info("Prediction saved for {}. Tokens used - input: {}, output: {}", tomorrow, inputTokens, outputTokens);
            return Optional.of(saved);

        } catch (Exception e) {
            log.error("Failed to generate prediction: {}", e.getMessage(), e);
            return Optional.empty();
        }
    }

    private String buildSummarizedPrompt() {
        StringBuilder sb = new StringBuilder();
        sb.append("## 한국 주식시장 데이터 분석 요청\n\n");
        sb.append("분석 기준일: ").append(LocalDate.now()).append("\n");
        sb.append("예측 대상일: ").append(LocalDate.now().plusDays(1)).append("\n\n");

        String[] stockCodes = targetStocks.split(",");

        // Section 1: Recent 5 days detailed data
        sb.append("### 최근 5거래일 상세 데이터\n");
        sb.append("종목코드,종목명,날짜,시가,종가,고가,저가,거래량,등락률(%)\n");

        LocalDate fiveDaysAgo = LocalDate.now().minusDays(10); // buffer for non-trading days
        for (String code : stockCodes) {
            code = code.trim();
            List<StockDaily> recentData = stockDailyRepository
                    .findByStockCodeAndTradeDateBetweenOrderByTradeDateAsc(code, fiveDaysAgo, LocalDate.now());

            // Take last 5 afternoon entries
            List<StockDaily> last5 = recentData.stream()
                    .filter(s -> s.getCollectionTime() == com.project.project1.stock.domain.CollectionTime.AFTERNOON_330PM)
                    .sorted(Comparator.comparing(StockDaily::getTradeDate).reversed())
                    .limit(5)
                    .sorted(Comparator.comparing(StockDaily::getTradeDate))
                    .toList();

            for (StockDaily s : last5) {
                sb.append(String.format("%s,%s,%s,%d,%d,%d,%d,%d,%s\n",
                        s.getStockCode(), s.getStockName(), s.getTradeDate(),
                        s.getOpenPrice(), s.getClosePrice(), s.getHighPrice(), s.getLowPrice(),
                        s.getVolume(), s.getChangeRate()));
            }
        }

        // Section 2: Weekly summary (6-20 trading days)
        sb.append("\n### 주간 요약 (6~20거래일 전)\n");
        sb.append("종목코드,종목명,주간시작일,주간종료일,평균종가,총거래량,주간등락률(%)\n");

        LocalDate twentyDaysAgo = LocalDate.now().minusDays(35);
        for (String code : stockCodes) {
            code = code.trim();
            List<StockDaily> data = stockDailyRepository
                    .findByStockCodeAndTradeDateBetweenOrderByTradeDateAsc(code, twentyDaysAgo, fiveDaysAgo);

            List<StockDaily> closingData = data.stream()
                    .filter(s -> s.getCollectionTime() == com.project.project1.stock.domain.CollectionTime.AFTERNOON_330PM)
                    .toList();

            if (closingData.isEmpty()) continue;

            // Group by week
            Map<Integer, List<StockDaily>> byWeek = closingData.stream()
                    .collect(Collectors.groupingBy(s -> s.getTradeDate().getDayOfYear() / 7));

            for (var entry : byWeek.entrySet()) {
                List<StockDaily> weekData = entry.getValue();
                if (weekData.isEmpty()) continue;

                BigDecimal avgClose = weekData.stream()
                        .map(s -> BigDecimal.valueOf(s.getClosePrice()))
                        .reduce(BigDecimal.ZERO, BigDecimal::add)
                        .divide(BigDecimal.valueOf(weekData.size()), 0, RoundingMode.HALF_UP);

                long totalVolume = weekData.stream().mapToLong(StockDaily::getVolume).sum();
                BigDecimal weeklyChange = weekData.get(weekData.size() - 1).getChangeRate();

                sb.append(String.format("%s,%s,%s,%s,%s,%d,%s\n",
                        weekData.get(0).getStockCode(), weekData.get(0).getStockName(),
                        weekData.get(0).getTradeDate(), weekData.get(weekData.size() - 1).getTradeDate(),
                        avgClose, totalVolume, weeklyChange));
            }
        }

        // Section 3: Monthly summary (21-60 trading days)
        sb.append("\n### 월간 요약 (21~60거래일 전)\n");
        sb.append("종목코드,종목명,월,평균종가,총거래량,월간변동성\n");

        LocalDate sixtyDaysAgo = LocalDate.now().minusDays(90);
        for (String code : stockCodes) {
            code = code.trim();
            List<StockDaily> data = stockDailyRepository
                    .findByStockCodeAndTradeDateBetweenOrderByTradeDateAsc(code, sixtyDaysAgo, twentyDaysAgo);

            List<StockDaily> closingData = data.stream()
                    .filter(s -> s.getCollectionTime() == com.project.project1.stock.domain.CollectionTime.AFTERNOON_330PM)
                    .toList();

            if (closingData.isEmpty()) continue;

            // Group by month
            Map<Integer, List<StockDaily>> byMonth = closingData.stream()
                    .collect(Collectors.groupingBy(s -> s.getTradeDate().getMonthValue()));

            for (var entry : byMonth.entrySet()) {
                List<StockDaily> monthData = entry.getValue();
                if (monthData.isEmpty()) continue;

                BigDecimal avgClose = monthData.stream()
                        .map(s -> BigDecimal.valueOf(s.getClosePrice()))
                        .reduce(BigDecimal.ZERO, BigDecimal::add)
                        .divide(BigDecimal.valueOf(monthData.size()), 0, RoundingMode.HALF_UP);

                long totalVolume = monthData.stream().mapToLong(StockDaily::getVolume).sum();

                // Calculate volatility (standard deviation of change rates)
                double meanChange = monthData.stream()
                        .mapToDouble(s -> s.getChangeRate().doubleValue())
                        .average().orElse(0);
                double volatility = Math.sqrt(monthData.stream()
                        .mapToDouble(s -> Math.pow(s.getChangeRate().doubleValue() - meanChange, 2))
                        .average().orElse(0));

                sb.append(String.format("%s,%s,%d월,%s,%d,%.2f\n",
                        monthData.get(0).getStockCode(), monthData.get(0).getStockName(),
                        entry.getKey(), avgClose, totalVolume, volatility));
            }
        }

        sb.append("\n위 데이터를 종합적으로 분석하여 다음 거래일 예측을 해주세요.\n");
        return sb.toString();
    }

    public Map<String, Object> getTokenUsage() {
        Long totalInput = marketPredictionRepository.sumInputTokens();
        Long totalOutput = marketPredictionRepository.sumOutputTokens();
        long count = marketPredictionRepository.count();

        // Opus pricing: $15/M input, $75/M output
        double inputCost = (totalInput / 1_000_000.0) * 15.0;
        double outputCost = (totalOutput / 1_000_000.0) * 75.0;
        double totalCost = inputCost + outputCost;

        Map<String, Object> usage = new LinkedHashMap<>();
        usage.put("totalPredictions", count);
        usage.put("totalInputTokens", totalInput);
        usage.put("totalOutputTokens", totalOutput);
        usage.put("estimatedCostUSD", Math.round(totalCost * 100.0) / 100.0);
        usage.put("estimatedCostKRW", Math.round(totalCost * 1400));
        return usage;
    }
}
