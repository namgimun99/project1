package com.project.project1.stock.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StockDailyDto {
    private String stockCode;
    private String stockName;
    private Long openPrice;
    private Long closePrice;
    private Long highPrice;
    private Long lowPrice;
    private Long volume;
    private Long tradingValue;
    private BigDecimal changeRate;
}
