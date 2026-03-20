package com.project.project1.stock.service;

import com.project.project1.stock.dto.StockDailyDto;

import java.time.LocalDate;
import java.util.Optional;

public interface StockApiClient {
    Optional<StockDailyDto> fetchDailyPrice(String stockCode, LocalDate date);
}
