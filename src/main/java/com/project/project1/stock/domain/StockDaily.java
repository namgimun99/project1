package com.project.project1.stock.domain;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "T_STOCK_DAILY",
       uniqueConstraints = @UniqueConstraint(columnNames = {"stockCode", "tradeDate", "collectionTime"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class StockDaily {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 10)
    private String stockCode;

    @Column(nullable = false, length = 50)
    private String stockName;

    @Column(nullable = false)
    private LocalDate tradeDate;

    private Long openPrice;
    private Long closePrice;
    private Long highPrice;
    private Long lowPrice;
    private Long volume;
    private Long tradingValue;

    @Column(precision = 10, scale = 2)
    private BigDecimal changeRate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CollectionTime collectionTime;

    private LocalDateTime collectedAt;

    @PrePersist
    protected void onCreate() {
        this.collectedAt = LocalDateTime.now();
    }
}
