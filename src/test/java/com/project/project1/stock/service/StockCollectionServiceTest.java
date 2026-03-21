package com.project.project1.stock.service;

import com.project.project1.stock.domain.CollectionTime;
import com.project.project1.stock.domain.StockDaily;
import com.project.project1.stock.dto.StockDailyDto;
import com.project.project1.stock.repository.StockDailyRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StockCollectionServiceTest {

    @Mock
    private StockApiClient stockApiClient;

    @Mock
    private StockDailyRepository stockDailyRepository;

    @InjectMocks
    private StockCollectionService collectionService;

    @Test
    @DisplayName("정상 수집: API 응답을 엔티티로 변환하여 저장")
    void collectAll_success() {
        ReflectionTestUtils.setField(collectionService, "targetStocks", "005930,000660");

        StockDailyDto dto1 = StockDailyDto.builder()
                .stockCode("005930").stockName("삼성전자")
                .openPrice(72000L).closePrice(73000L).highPrice(73500L).lowPrice(71500L)
                .volume(15000000L).tradingValue(1095000000000L)
                .changeRate(new BigDecimal("1.39"))
                .build();

        StockDailyDto dto2 = StockDailyDto.builder()
                .stockCode("000660").stockName("SK하이닉스")
                .openPrice(180000L).closePrice(183000L).highPrice(184000L).lowPrice(179000L)
                .volume(5000000L).tradingValue(915000000000L)
                .changeRate(new BigDecimal("1.67"))
                .build();

        // 중복 데이터 없음
        when(stockDailyRepository.findByStockCodeAndTradeDateAndCollectionTime(
                anyString(), any(LocalDate.class), any(CollectionTime.class)))
                .thenReturn(Optional.empty());

        when(stockApiClient.fetchDailyPrice(eq("005930"), any())).thenReturn(Optional.of(dto1));
        when(stockApiClient.fetchDailyPrice(eq("000660"), any())).thenReturn(Optional.of(dto2));

        when(stockDailyRepository.save(any(StockDaily.class))).thenAnswer(invocation -> invocation.getArgument(0));

        List<StockDaily> result = collectionService.collectAll(CollectionTime.AFTERNOON_330PM);

        assertEquals(2, result.size());
        verify(stockDailyRepository, times(2)).save(any(StockDaily.class));
    }

    @Test
    @DisplayName("이미 수집된 종목은 건너뜀")
    void collectAll_skipDuplicate() {
        ReflectionTestUtils.setField(collectionService, "targetStocks", "005930");

        // 이미 데이터 존재
        when(stockDailyRepository.findByStockCodeAndTradeDateAndCollectionTime(
                eq("005930"), any(LocalDate.class), eq(CollectionTime.MORNING_9AM)))
                .thenReturn(Optional.of(StockDaily.builder().build()));

        List<StockDaily> result = collectionService.collectAll(CollectionTime.MORNING_9AM);

        assertEquals(0, result.size());
        verify(stockApiClient, never()).fetchDailyPrice(anyString(), any());
    }

    @Test
    @DisplayName("거래량 0인 종목(공휴일)은 건너뜀")
    void collectAll_skipZeroVolume() {
        ReflectionTestUtils.setField(collectionService, "targetStocks", "005930");

        StockDailyDto zeroVolumeDto = StockDailyDto.builder()
                .stockCode("005930").stockName("삼성전자")
                .openPrice(0L).closePrice(0L).highPrice(0L).lowPrice(0L)
                .volume(0L).tradingValue(0L).changeRate(BigDecimal.ZERO)
                .build();

        when(stockDailyRepository.findByStockCodeAndTradeDateAndCollectionTime(
                anyString(), any(), any())).thenReturn(Optional.empty());
        when(stockApiClient.fetchDailyPrice(eq("005930"), any())).thenReturn(Optional.of(zeroVolumeDto));

        List<StockDaily> result = collectionService.collectAll(CollectionTime.MORNING_9AM);

        assertEquals(0, result.size());
        verify(stockDailyRepository, never()).save(any());
    }

    @Test
    @DisplayName("API 응답이 빈 경우 처리")
    void collectAll_apiReturnsEmpty() {
        ReflectionTestUtils.setField(collectionService, "targetStocks", "005930");

        when(stockDailyRepository.findByStockCodeAndTradeDateAndCollectionTime(
                anyString(), any(), any())).thenReturn(Optional.empty());
        when(stockApiClient.fetchDailyPrice(anyString(), any())).thenReturn(Optional.empty());

        List<StockDaily> result = collectionService.collectAll(CollectionTime.MORNING_9AM);

        assertEquals(0, result.size());
        verify(stockDailyRepository, never()).save(any());
    }
}
