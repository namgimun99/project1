package com.project.project1.stock.repository;

import com.project.project1.stock.domain.CollectionTime;
import com.project.project1.stock.domain.StockDaily;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
class StockDailyRepositoryTest {

    @Autowired
    private StockDailyRepository stockDailyRepository;

    private LocalDate today = LocalDate.of(2026, 3, 20);

    @BeforeEach
    void setUp() {
        stockDailyRepository.deleteAll();

        // 삼성전자 오전 데이터
        stockDailyRepository.save(StockDaily.builder()
                .stockCode("005930").stockName("삼성전자").tradeDate(today)
                .openPrice(72000L).closePrice(72500L).highPrice(73000L).lowPrice(71500L)
                .volume(10000000L).tradingValue(725000000000L)
                .changeRate(new BigDecimal("0.69"))
                .collectionTime(CollectionTime.MORNING_9AM)
                .build());

        // 삼성전자 오후 데이터
        stockDailyRepository.save(StockDaily.builder()
                .stockCode("005930").stockName("삼성전자").tradeDate(today)
                .openPrice(72000L).closePrice(73000L).highPrice(73500L).lowPrice(71500L)
                .volume(15000000L).tradingValue(1095000000000L)
                .changeRate(new BigDecimal("1.39"))
                .collectionTime(CollectionTime.AFTERNOON_330PM)
                .build());

        // SK하이닉스 오후 데이터
        stockDailyRepository.save(StockDaily.builder()
                .stockCode("000660").stockName("SK하이닉스").tradeDate(today)
                .openPrice(180000L).closePrice(183000L).highPrice(184000L).lowPrice(179000L)
                .volume(5000000L).tradingValue(915000000000L)
                .changeRate(new BigDecimal("1.67"))
                .collectionTime(CollectionTime.AFTERNOON_330PM)
                .build());

        // 삼성전자 전날 데이터
        stockDailyRepository.save(StockDaily.builder()
                .stockCode("005930").stockName("삼성전자").tradeDate(today.minusDays(1))
                .openPrice(71000L).closePrice(72000L).highPrice(72500L).lowPrice(70500L)
                .volume(12000000L).tradingValue(864000000000L)
                .changeRate(new BigDecimal("1.41"))
                .collectionTime(CollectionTime.AFTERNOON_330PM)
                .build());
    }

    @Test
    @DisplayName("날짜로 전체 종목 데이터 조회")
    void findByTradeDate() {
        List<StockDaily> result = stockDailyRepository.findByTradeDateOrderByStockCodeAsc(today);
        assertEquals(3, result.size());
        // stockCode 오름차순: 000660 -> 005930 (2건)
        assertEquals("000660", result.get(0).getStockCode());
        assertEquals("005930", result.get(1).getStockCode());
    }

    @Test
    @DisplayName("종목코드 + 기간으로 데이터 조회")
    void findByStockCodeAndDateRange() {
        List<StockDaily> result = stockDailyRepository
                .findByStockCodeAndTradeDateBetweenOrderByTradeDateAsc(
                        "005930", today.minusDays(1), today);
        assertEquals(3, result.size()); // 전날 1건 + 오늘 2건
    }

    @Test
    @DisplayName("종목코드 + 날짜 + 수집시간으로 단일 조회")
    void findByCodeAndDateAndTime() {
        Optional<StockDaily> result = stockDailyRepository
                .findByStockCodeAndTradeDateAndCollectionTime(
                        "005930", today, CollectionTime.AFTERNOON_330PM);
        assertTrue(result.isPresent());
        assertEquals(73000L, result.get().getClosePrice());
    }

    @Test
    @DisplayName("존재하지 않는 데이터 조회 시 empty 반환")
    void findNonExisting() {
        Optional<StockDaily> result = stockDailyRepository
                .findByStockCodeAndTradeDateAndCollectionTime(
                        "999999", today, CollectionTime.MORNING_9AM);
        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("종목별 데이터 건수 카운트")
    void countByStockCode() {
        long count = stockDailyRepository.countByStockCode("005930");
        assertEquals(3, count); // 오전 1 + 오후 1 + 전날 1
    }
}
