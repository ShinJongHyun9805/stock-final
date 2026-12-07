package com.tf.stock.common.external.tossinvest;

import com.tf.stock.common.external.etf.EtfRealtimeQuoteLookupPort;
import com.tf.stock.common.external.etf.EtfRealtimeQuoteLookupResponse;
import com.tf.stock.common.external.etf.EtfRealtimeQuoteLookupResult;
import java.math.BigDecimal;
import java.net.URI;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class TossInvestRealtimeQuoteClient implements EtfRealtimeQuoteLookupPort {

    // ETF의 provider 값이 아래 값이면 이 어댑터가 토스증권 Open API를 호출한다.
    private static final String PROVIDER = "TOSSINVEST";
    private static final String PROVIDER_ALIAS = "TOSS";

    // 토스 현재가 API는 한 번의 요청에 최대 200개 종목까지 받을 수 있다.
    private static final int MAX_SYMBOLS_PER_REQUEST = 200;

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final TossInvestAccessTokenProvider accessTokenProvider;
    private final String baseUrl;

    public TossInvestRealtimeQuoteClient(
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

    @Override
    public EtfRealtimeQuoteLookupResponse findLatestQuotes(String provider, List<String> providerSymbols) {
        // 다른 provider를 위한 호출이면 아무 일도 하지 않고 빈 응답을 반환한다.
        if (!supports(provider) || providerSymbols.isEmpty()) {
            return EtfRealtimeQuoteLookupResponse.empty();
        }

        // 입력 심볼을 토스 API 형식에 맞게 정리하고, 빈 심볼은 실패로 기록한다.
        Map<String, String> failures = new HashMap<>();
        List<String> normalizedSymbols = normalizeSymbols(providerSymbols, failures);
        if (normalizedSymbols.isEmpty()) {
            return new EtfRealtimeQuoteLookupResponse(Map.of(), failures);
        }

        // 운영 환경에서 env가 빠져도 서버 기동은 막지 않고, 실제 조회 결과만 실패로 남긴다.
        if (!accessTokenProvider.isConfigured()) {
            normalizedSymbols.forEach(symbol -> failures.put(symbol, "Toss Invest API credentials are not configured"));
            return new EtfRealtimeQuoteLookupResponse(Map.of(), failures);
        }

        // 토큰은 내부에서 캐시하고, 현재가는 200개씩 묶어 요청 수를 줄인다.
        String bearerToken = accessTokenProvider.getValidAccessToken();
        Map<String, EtfRealtimeQuoteLookupResult> results = new HashMap<>();
        for (List<String> chunk : chunk(normalizedSymbols, MAX_SYMBOLS_PER_REQUEST)) {
            try {
                results.putAll(fetchPriceChunk(bearerToken, chunk));
            } catch (RestClientResponseException exception) {
                String message = toLookupFailureMessage(exception);
                chunk.forEach(symbol -> failures.put(symbol, message));
            } catch (Exception exception) {
                String message = "Toss Invest 현재가 조회 실패: " + exception.getMessage();
                chunk.forEach(symbol -> failures.put(symbol, message));
            }
        }

        // API 응답에 누락된 종목은 수집 누락을 알 수 있게 실패 항목으로 남긴다.
        normalizedSymbols.stream()
                .filter(symbol -> !results.containsKey(symbol))
                .forEach(symbol -> failures.putIfAbsent(symbol, "Toss Invest quote not found"));
        return new EtfRealtimeQuoteLookupResponse(results, failures);
    }

    private boolean supports(String provider) {
        return PROVIDER.equalsIgnoreCase(provider) || PROVIDER_ALIAS.equalsIgnoreCase(provider);
    }

    private Map<String, EtfRealtimeQuoteLookupResult> fetchPriceChunk(String bearerToken, List<String> symbols) {
        // symbols=005930,AAPL 처럼 콤마로 묶어 한 번에 현재가를 조회한다.
        URI uri = UriComponentsBuilder.fromUriString(baseUrl)
                .path("/api/v1/prices")
                .queryParam("symbols", String.join(",", symbols))
                .build()
                .encode()
                .toUri();

        String responseBody = restClient.get()
                .uri(uri)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearerToken)
                .retrieve()
                .body(String.class);
        return parsePrices(responseBody);
    }

    private Map<String, EtfRealtimeQuoteLookupResult> parsePrices(String responseBody) {
        // 토스 성공 응답은 { "result": [...] } envelope 안에 현재가 배열이 들어온다.
        Map<String, EtfRealtimeQuoteLookupResult> results = new HashMap<>();
        JsonNode prices = readJson(responseBody).path("result");
        for (JsonNode price : prices) {
            String symbol = normalizeSymbol(price.path("symbol").asString());
            BigDecimal lastPrice = decimalOrNull(price.path("lastPrice").asString());
            if (symbol.isBlank() || lastPrice == null) {
                continue;
            }

            // 토스 현재가 응답에는 등락/거래량이 없으므로 price와 marketTime만 채운다.
            results.put(symbol, new EtfRealtimeQuoteLookupResult(
                    symbol,
                    marketTimeOrNull(price.path("timestamp").asString()),
                    lastPrice,
                    null,
                    null,
                    null
            ));
        }
        return results;
    }

    private List<String> normalizeSymbols(List<String> providerSymbols, Map<String, String> failures) {
        // 중복 심볼은 제거하되 입력 순서는 유지한다.
        Set<String> normalizedSymbols = new LinkedHashSet<>();
        for (String providerSymbol : providerSymbols) {
            String normalizedSymbol = normalizeSymbol(providerSymbol);
            if (normalizedSymbol.isBlank()) {
                failures.put(String.valueOf(providerSymbol), "Toss Invest provider symbol is blank");
                continue;
            }
            normalizedSymbols.add(normalizedSymbol);
        }
        return new ArrayList<>(normalizedSymbols);
    }

    private List<List<String>> chunk(List<String> symbols, int size) {
        List<List<String>> chunks = new ArrayList<>();
        for (int index = 0; index < symbols.size(); index += size) {
            chunks.add(symbols.subList(index, Math.min(index + size, symbols.size())));
        }
        return chunks;
    }

    private String toLookupFailureMessage(RestClientResponseException exception) {
        // 429일 때 Retry-After 헤더가 오면 실행 이력 메시지에 같이 남긴다.
        String apiMessage = tossErrorMessage(exception.getResponseBodyAsString());
        String retryAfter = exception.getResponseHeaders() == null
                ? null
                : exception.getResponseHeaders().getFirst(HttpHeaders.RETRY_AFTER);
        String suffix = retryAfter == null || retryAfter.isBlank() ? "" : " (Retry-After: " + retryAfter + "s)";
        return "Toss Invest 현재가 조회 실패: HTTP %s - %s%s".formatted(
                exception.getStatusCode().value(),
                apiMessage == null || apiMessage.isBlank() ? exception.getStatusText() : apiMessage,
                suffix
        );
    }

    private String tossErrorMessage(String responseBody) {
        // 토스 실패 응답은 { "error": { "code": "...", "message": "..." } } 형태다.
        if (responseBody == null || responseBody.isBlank()) {
            return null;
        }
        try {
            JsonNode error = objectMapper.readTree(responseBody).path("error");
            String message = error.path("message").asString(null);
            if (message != null && !message.isBlank()) {
                return message;
            }
            return error.path("code").asString(null);
        } catch (Exception exception) {
            return null;
        }
    }

    private JsonNode readJson(String responseBody) {
        try {
            return objectMapper.readTree(responseBody);
        } catch (Exception exception) {
            throw new IllegalStateException("Toss Invest response parse failed", exception);
        }
    }

    private String normalizeSymbol(String symbol) {
        return symbol == null ? "" : symbol.trim().toUpperCase();
    }

    private BigDecimal decimalOrNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private LocalDateTime marketTimeOrNull(String value) {
        // 예: 2026-03-25T09:30:00.123+09:00
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return OffsetDateTime.parse(value).toLocalDateTime();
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
