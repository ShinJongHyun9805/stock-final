package com.tf.stock.common.external.tossinvest;

import com.tf.stock.common.external.market.MarketIndexLookupPort;
import com.tf.stock.common.external.market.MarketIndexLookupResult;
import java.math.BigDecimal;
import java.math.MathContext;
import java.net.URI;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class TossInvestMarketIndexClient implements MarketIndexLookupPort {

    private static final Logger log = LoggerFactory.getLogger(TossInvestMarketIndexClient.class);
    private static final String PROVIDER = "TOSSINVEST";
    private static final String PROVIDER_ALIAS = "TOSS";
    private static final String DEFAULT_BASE_URL = "https://openapi.tossinvest.com";
    private static final String DEFAULT_WTS_BASE_URL = "https://wts-info-api.tossinvest.com";

    // 토스 Market Indicators 공식 카탈로그. 여기에 없는 WTS 인덱스 심볼은 Market Data /prices로 조회한다.
    private static final Set<String> SUPPORTED_SYMBOLS = Set.of(
            "KOSPI",
            "KOSDAQ",
            "KR_BOND_2Y",
            "KR_BOND_3Y",
            "KR_BOND_5Y",
            "KR_BOND_10Y",
            "KR_BOND_20Y",
            "KR_BOND_30Y"
    );

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final TossInvestAccessTokenProvider accessTokenProvider;
    private final String baseUrl;
    private final String wtsBaseUrl;

    public TossInvestMarketIndexClient(
            RestClient.Builder restClientBuilder,
            TossInvestAccessTokenProvider accessTokenProvider,
            @Value("${stock.toss-invest.base-url}") String baseUrl,
            @Value("${stock.toss-invest.wts-base-url:https://wts-info-api.tossinvest.com}") String wtsBaseUrl
    ) {
        this.restClient = restClientBuilder
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .build();
        this.objectMapper = new ObjectMapper();
        this.accessTokenProvider = accessTokenProvider;
        this.baseUrl = removeTrailingSlash(baseUrl, DEFAULT_BASE_URL);
        this.wtsBaseUrl = removeTrailingSlash(wtsBaseUrl, DEFAULT_WTS_BASE_URL);
    }

    @Override
    public Optional<MarketIndexLookupResult> findLatestIndex(String provider, String providerSymbol) {
        String symbol = normalizeSymbol(providerSymbol);
        if (!supports(provider) || symbol.isBlank()) {
            return Optional.empty();
        }

        try {
            if (SUPPORTED_SYMBOLS.contains(symbol)) {
                if (!accessTokenProvider.isConfigured()) {
                    return Optional.empty();
                }
                String bearerToken = accessTokenProvider.getValidAccessToken();
                return fetchMarketIndicatorPrice(bearerToken, symbol);
            }
            return fetchWtsIndexPrice(symbol);
        } catch (Exception exception) {
            log.warn(
                    "Market index lookup failed. provider={}, symbol={}, baseUrl={}, wtsBaseUrl={}",
                    provider,
                    symbol,
                    baseUrl,
                    wtsBaseUrl,
                    exception
            );
            return Optional.empty();
        }
    }

    private Optional<MarketIndexLookupResult> fetchMarketIndicatorPrice(String bearerToken, String symbol) {
        URI uri = UriComponentsBuilder.fromUriString(baseUrl)
                .path("/api/v1/market-indicators/prices")
                .queryParam("symbols", symbol)
                .build()
                .encode()
                .toUri();
        String responseBody = restClient.get()
                .uri(uri)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearerToken)
                .retrieve()
                .body(String.class);
        return parseLatestIndex(responseBody, symbol);
    }

    private Optional<MarketIndexLookupResult> fetchWtsIndexPrice(String symbol) {
        URI uri = UriComponentsBuilder.fromUriString(wtsBaseUrl)
                .path("/api/v3/stock-prices")
                .queryParam("productCodes", symbol)
                .build()
                .encode()
                .toUri();
        String responseBody = restClient.get()
                .uri(uri)
                .header(HttpHeaders.USER_AGENT, "Mozilla/5.0")
                .retrieve()
                .body(String.class);
        return parseWtsIndexPrice(responseBody, symbol);
    }

    private Optional<MarketIndexLookupResult> parseLatestIndex(String responseBody, String symbol) {
        try {
            JsonNode indicators = objectMapper.readTree(responseBody).path("result");
            for (JsonNode indicator : indicators) {
                String responseSymbol = normalizeSymbol(indicator.path("symbol").asString());
                BigDecimal lastPrice = decimalOrNull(indicator.path("lastPrice").asString());
                if (symbol.equals(responseSymbol) && lastPrice != null) {
                    return Optional.of(new MarketIndexLookupResult(
                            symbol,
                            tradeDateOrNull(indicator.path("timestamp").asString()),
                            lastPrice,
                            null,
                            null
                    ));
                }
            }
            log.warn("Market indicator response did not contain symbol. symbol={}, body={}", symbol, responseBody);
            return Optional.empty();
        } catch (Exception exception) {
            log.warn("Market indicator response parse failed. symbol={}, body={}", symbol, responseBody, exception);
            return Optional.empty();
        }
    }

    private Optional<MarketIndexLookupResult> parseWtsIndexPrice(String responseBody, String symbol) {
        try {
            JsonNode prices = objectMapper.readTree(responseBody).path("result");
            for (JsonNode price : prices) {
                String responseSymbol = normalizeSymbol(price.path("productCode").asString());
                BigDecimal close = decimalOrNull(price.path("close"));
                BigDecimal base = decimalOrNull(price.path("base"));
                if (symbol.equals(responseSymbol) && close != null) {
                    BigDecimal change = base == null ? null : close.subtract(base);
                    BigDecimal changeRate = calculateChangeRate(change, base);
                    return Optional.of(new MarketIndexLookupResult(
                            symbol,
                            tradeDateOrNull(price.path("tradingEnd").asString()),
                            close,
                            change,
                            changeRate
                    ));
                }
            }
            log.warn("WTS stock-prices response did not contain symbol. symbol={}, body={}", symbol, responseBody);
            return Optional.empty();
        } catch (Exception exception) {
            log.warn("WTS stock-prices response parse failed. symbol={}, body={}", symbol, responseBody, exception);
            return Optional.empty();
        }
    }

    private boolean supports(String provider) {
        return PROVIDER.equalsIgnoreCase(provider) || PROVIDER_ALIAS.equalsIgnoreCase(provider);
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

    private BigDecimal decimalOrNull(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return null;
        }
        return decimalOrNull(node.asString());
    }

    private BigDecimal calculateChangeRate(BigDecimal change, BigDecimal base) {
        if (change == null || base == null || BigDecimal.ZERO.compareTo(base) == 0) {
            return null;
        }
        return change.divide(base, MathContext.DECIMAL64)
                .multiply(BigDecimal.valueOf(100));
    }

    private LocalDate tradeDateOrNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return OffsetDateTime.parse(value).toLocalDate();
        } catch (Exception exception) {
            return null;
        }
    }

    private String removeTrailingSlash(String value, String defaultValue) {
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }
}
