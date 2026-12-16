package com.tf.stock.common.external.tossinvest;

import com.tf.stock.common.external.market.UsMarketCalendarLookupPort;
import com.tf.stock.common.external.market.UsMarketSession;
import java.net.URI;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.client.RestClientResponseException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Component
public class TossInvestUsMarketCalendarClient implements UsMarketCalendarLookupPort {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final TossInvestAccessTokenProvider accessTokenProvider;
    private final String baseUrl;

    public TossInvestUsMarketCalendarClient(
            RestClient.Builder restClientBuilder,
            @Value("${stock.toss-invest.base-url}") String baseUrl,
            TossInvestAccessTokenProvider accessTokenProvider
    ) {
        this.restClient = restClientBuilder
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .build();
        this.objectMapper = new ObjectMapper();
        this.accessTokenProvider = accessTokenProvider;
        this.baseUrl = removeTrailingSlash(baseUrl);
    }

    /**
     * 토스 미국 시장 캘린더에서 전영업일/기준일/다음영업일 정규장 종료 시간을 조회한다.
     */
    @Override
    public List<UsMarketSession> findSessions(LocalDate baseDate) {
        if (baseDate == null || !accessTokenProvider.isConfigured()) {
            return List.of();
        }

        for (int attempt = 0; attempt < 2; attempt++) {
            try {
                return requestSessions(baseDate);
            } catch (RestClientResponseException ex) {
                int status = ex.getStatusCode().value();
                log.warn("미국 캘린더 조회 실패. date={}, status={}", baseDate, status);
                if (attempt > 0 || (status != 429 && status < 500)) break;
                try {
                    Thread.sleep(1500);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    break;
                }
            } catch (Exception ex) {
                log.warn("미국 캘린더 조회 실패. date={}, type={}", baseDate, ex.getClass().getSimpleName());
                break;
            }
        }
        return List.of();
    }

    private List<UsMarketSession> requestSessions(LocalDate baseDate) {
        URI uri = UriComponentsBuilder.fromUriString(baseUrl)
                .path("/api/v1/market-calendar/US")
                .queryParam("date", baseDate)
                .build()
                .encode()
                .toUri();
        String responseBody = restClient.get()
                .uri(uri)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessTokenProvider.getValidAccessToken())
                .retrieve()
                .body(String.class);
        return parseSessions(responseBody);
    }

    private List<UsMarketSession> parseSessions(String responseBody) {
        try {
            JsonNode result = objectMapper.readTree(responseBody).path("result");
            List<UsMarketSession> sessions = new ArrayList<>();
            addSession(sessions, result.path("previousBusinessDay"));
            addSession(sessions, result.path("today"));
            addSession(sessions, result.path("nextBusinessDay"));
            return sessions;
        } catch (Exception exception) {
            log.warn("미국 캘린더 응답 해석 실패. type={}", exception.getClass().getSimpleName());
            return List.of();
        }
    }

    private void addSession(List<UsMarketSession> sessions, JsonNode day) {
        if (day == null || day.isMissingNode() || day.isNull()) {
            return;
        }

        LocalDate marketDate = dateOrNull(day.path("date").asString());
        OffsetDateTime regularMarketEndAt = offsetDateTimeOrNull(day.path("regularMarket").path("endTime").asString());
        if (marketDate != null && regularMarketEndAt != null) {
            sessions.add(new UsMarketSession(marketDate, regularMarketEndAt));
        }
    }

    private LocalDate dateOrNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(value);
        } catch (Exception exception) {
            return null;
        }
    }

    private OffsetDateTime offsetDateTimeOrNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return OffsetDateTime.parse(value);
        } catch (Exception exception) {
            return null;
        }
    }

    private String removeTrailingSlash(String value) {
        if (value == null || value.isBlank()) {
            return "https://openapi.tossinvest.com";
        }
        return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }
}
