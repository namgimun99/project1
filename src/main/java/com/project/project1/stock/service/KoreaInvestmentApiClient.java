package com.project.project1.stock.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.project.project1.stock.dto.StockDailyDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.Optional;

@Service
@Slf4j
public class KoreaInvestmentApiClient implements StockApiClient {

    private final WebClient webClient;
    private final String appKey;
    private final String appSecret;

    private String accessToken;
    private LocalDateTime tokenExpiresAt;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    public KoreaInvestmentApiClient(
            @Value("${stock.api.base-url}") String baseUrl,
            @Value("${stock.api.app-key}") String appKey,
            @Value("${stock.api.app-secret}") String appSecret) {
        this.appKey = appKey;
        this.appSecret = appSecret;
        this.webClient = WebClient.builder()
                .baseUrl(baseUrl)
                .build();
    }

    @Override
    public Optional<StockDailyDto> fetchDailyPrice(String stockCode, LocalDate date) {
        try {
            ensureToken();

            JsonNode response = webClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/uapi/domestic-stock/v1/quotations/inquire-daily-itemchartprice")
                            .queryParam("FID_COND_MRKT_DIV_CODE", "J")
                            .queryParam("FID_INPUT_ISCD", stockCode)
                            .queryParam("FID_INPUT_DATE_1", date.format(DATE_FMT))
                            .queryParam("FID_INPUT_DATE_2", date.format(DATE_FMT))
                            .queryParam("FID_PERIOD_DIV_CODE", "D")
                            .queryParam("FID_ORG_ADJ_PRC", "0")
                            .build())
                    .header("authorization", "Bearer " + accessToken)
                    .header("appkey", appKey)
                    .header("appsecret", appSecret)
                    .header("tr_id", "FHKST03010100")
                    .header("Content-Type", "application/json; charset=utf-8")
                    .retrieve()
                    .bodyToMono(JsonNode.class)
                    .block();

            if (response == null || !response.has("output2") || response.get("output2").isEmpty()) {
                log.warn("No data returned for stock {} on {}", stockCode, date);
                return Optional.empty();
            }

            JsonNode item = response.get("output2").get(0);
            String stockName = response.has("output1") ? response.get("output1").path("hts_kor_isnm").asText(stockCode) : stockCode;

            return Optional.of(StockDailyDto.builder()
                    .stockCode(stockCode)
                    .stockName(stockName)
                    .openPrice(parseLong(item, "stck_oprc"))
                    .closePrice(parseLong(item, "stck_clpr"))
                    .highPrice(parseLong(item, "stck_hgpr"))
                    .lowPrice(parseLong(item, "stck_lwpr"))
                    .volume(parseLong(item, "acml_vol"))
                    .tradingValue(parseLong(item, "acml_tr_pbmn"))
                    .changeRate(parseBigDecimal(item, "prdy_ctrt"))
                    .build());

        } catch (Exception e) {
            log.error("Failed to fetch stock data for {} on {}: {}", stockCode, date, e.getMessage());
            return Optional.empty();
        }
    }

    private void ensureToken() {
        if (accessToken != null && tokenExpiresAt != null && LocalDateTime.now().isBefore(tokenExpiresAt)) {
            return;
        }

        log.info("Requesting new OAuth token from Korea Investment API");

        JsonNode tokenResponse = webClient.post()
                .uri("/oauth2/tokenP")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of(
                        "grant_type", "client_credentials",
                        "appkey", appKey,
                        "appsecret", appSecret
                ))
                .retrieve()
                .bodyToMono(JsonNode.class)
                .block();

        if (tokenResponse != null && tokenResponse.has("access_token")) {
            this.accessToken = tokenResponse.get("access_token").asText();
            this.tokenExpiresAt = LocalDateTime.now().plusHours(23);
            log.info("OAuth token acquired, expires at {}", tokenExpiresAt);
        } else {
            throw new RuntimeException("Failed to obtain OAuth token from Korea Investment API");
        }
    }

    private Long parseLong(JsonNode node, String field) {
        if (node.has(field) && !node.get(field).asText().isEmpty()) {
            try {
                return Long.parseLong(node.get(field).asText().trim());
            } catch (NumberFormatException e) {
                return 0L;
            }
        }
        return 0L;
    }

    private BigDecimal parseBigDecimal(JsonNode node, String field) {
        if (node.has(field) && !node.get(field).asText().isEmpty()) {
            try {
                return new BigDecimal(node.get(field).asText().trim());
            } catch (NumberFormatException e) {
                return BigDecimal.ZERO;
            }
        }
        return BigDecimal.ZERO;
    }
}
