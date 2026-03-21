package com.project.project1.stock.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class StockDailyTest {

    @Test
    @DisplayName("StockDaily 빌더로 엔티티 생성")
    void buildStockDaily() {
        StockDaily stock = StockDaily.builder()
                .stockCode("005930")
                .stockName("삼성전자")
                .tradeDate(LocalDate.of(2026, 3, 20))
                .openPrice(72000L)
                .closePrice(73000L)
                .highPrice(73500L)
                .lowPrice(71500L)
                .volume(15000000L)
                .tradingValue(1095000000000L)
                .changeRate(new BigDecimal("1.39"))
                .collectionTime(CollectionTime.AFTERNOON_330PM)
                .build();

        assertEquals("005930", stock.getStockCode());
        assertEquals("삼성전자", stock.getStockName());
        assertEquals(72000L, stock.getOpenPrice());
        assertEquals(73000L, stock.getClosePrice());
        assertEquals(73500L, stock.getHighPrice());
        assertEquals(71500L, stock.getLowPrice());
        assertEquals(15000000L, stock.getVolume());
        assertEquals(CollectionTime.AFTERNOON_330PM, stock.getCollectionTime());
        assertEquals(LocalDate.of(2026, 3, 20), stock.getTradeDate());
        assertEquals(new BigDecimal("1.39"), stock.getChangeRate());
    }

    @Test
    @DisplayName("CollectionTime enum 값 확인")
    void collectionTimeValues() {
        assertEquals(2, CollectionTime.values().length);
        assertEquals(CollectionTime.MORNING_9AM, CollectionTime.valueOf("MORNING_9AM"));
        assertEquals(CollectionTime.AFTERNOON_330PM, CollectionTime.valueOf("AFTERNOON_330PM"));
    }
}
