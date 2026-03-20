package com.project.project1.stock.service;

import com.project.project1.stock.domain.CollectionTime;
import com.project.project1.stock.domain.StockDaily;
import com.project.project1.stock.dto.StockDailyDto;
import com.project.project1.stock.repository.StockDailyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class StockCollectionService {

    private final StockApiClient stockApiClient;
    private final StockDailyRepository stockDailyRepository;

    @Value("${stock.api.target-stocks}")
    private String targetStocks;

    @Transactional
    public List<StockDaily> collectAll(CollectionTime collectionTime) {
        LocalDate today = LocalDate.now();
        String[] stockCodes = targetStocks.split(",");
        List<StockDaily> collected = new ArrayList<>();

        log.info("Starting collection for {} stocks at {}", stockCodes.length, collectionTime);

        for (String stockCode : stockCodes) {
            stockCode = stockCode.trim();

            // Skip if already collected
            if (stockDailyRepository.findByStockCodeAndTradeDateAndCollectionTime(
                    stockCode, today, collectionTime).isPresent()) {
                log.debug("Data already exists for {} on {} at {}", stockCode, today, collectionTime);
                continue;
            }

            stockApiClient.fetchDailyPrice(stockCode, today).ifPresent(dto -> {
                // Skip if volume is 0 (holiday/non-trading day)
                if (dto.getVolume() == null || dto.getVolume() == 0) {
                    log.info("Skipping {} - no trading volume (possibly holiday)", dto.getStockCode());
                    return;
                }

                StockDaily entity = StockDaily.builder()
                        .stockCode(dto.getStockCode())
                        .stockName(dto.getStockName())
                        .tradeDate(today)
                        .openPrice(dto.getOpenPrice())
                        .closePrice(dto.getClosePrice())
                        .highPrice(dto.getHighPrice())
                        .lowPrice(dto.getLowPrice())
                        .volume(dto.getVolume())
                        .tradingValue(dto.getTradingValue())
                        .changeRate(dto.getChangeRate())
                        .collectionTime(collectionTime)
                        .build();

                collected.add(stockDailyRepository.save(entity));
                log.debug("Saved {} ({}) - close: {}", dto.getStockName(), dto.getStockCode(), dto.getClosePrice());
            });

            // Rate limiting: small delay between API calls
            try {
                Thread.sleep(200);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        log.info("Collection complete: {} records saved for {}", collected.size(), collectionTime);
        return collected;
    }
}
