package com.project.project1.stock.repository;

import com.project.project1.stock.domain.CollectionTime;
import com.project.project1.stock.domain.StockDaily;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface StockDailyRepository extends JpaRepository<StockDaily, Long> {

    List<StockDaily> findByStockCodeAndTradeDateBetweenOrderByTradeDateAsc(
            String stockCode, LocalDate from, LocalDate to);

    Optional<StockDaily> findByStockCodeAndTradeDateAndCollectionTime(
            String stockCode, LocalDate date, CollectionTime time);

    List<StockDaily> findByTradeDateOrderByStockCodeAsc(LocalDate date);

    long countByStockCode(String stockCode);

    @Query("SELECT DISTINCT s.tradeDate FROM StockDaily s WHERE s.stockCode = :stockCode ORDER BY s.tradeDate DESC")
    List<LocalDate> findDistinctTradeDatesByStockCode(@Param("stockCode") String stockCode);

    @Query("SELECT s FROM StockDaily s WHERE s.stockCode = :stockCode AND s.collectionTime = 'AFTERNOON_330PM' ORDER BY s.tradeDate DESC")
    List<StockDaily> findClosingDataByStockCode(@Param("stockCode") String stockCode);
}
