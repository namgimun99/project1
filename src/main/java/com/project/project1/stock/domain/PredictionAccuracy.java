package com.project.project1.stock.domain;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "T_PREDICTION_ACCURACY",
       uniqueConstraints = @UniqueConstraint(columnNames = {"predictionDate", "stockCode"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class PredictionAccuracy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDate predictionDate;

    @Column(nullable = false, length = 10)
    private String stockCode;

    @Column(length = 50)
    private String stockName;

    @Column(nullable = false, length = 10)
    private String predictedDirection; // 상승, 하락, 보합

    private Long predictedPrice;
    private Long actualClosePrice;

    @Column(precision = 10, scale = 2)
    private BigDecimal errorRate; // 오차율 (%)

    private Boolean directionCorrect; // 방향 예측 성공 여부

    private LocalDateTime evaluatedAt;

    @PrePersist
    protected void onCreate() {
        this.evaluatedAt = LocalDateTime.now();
    }
}
