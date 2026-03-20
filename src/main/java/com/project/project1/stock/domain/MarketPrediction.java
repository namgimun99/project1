package com.project.project1.stock.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "T_MARKET_PREDICTION")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class MarketPrediction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDate predictionDate;

    @Column(columnDefinition = "TEXT")
    private String analysisPrompt;

    @Column(columnDefinition = "LONGTEXT")
    private String predictionResult;

    private Integer inputTokens;
    private Integer outputTokens;

    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }
}
