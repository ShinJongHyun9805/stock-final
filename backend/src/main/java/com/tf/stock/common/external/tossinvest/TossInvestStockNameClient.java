package com.tf.stock.common.external.tossinvest;

import com.tf.stock.common.external.dashboard.StockNameLookupPort;
import com.tf.stock.common.external.dashboard.StockTickerCatalogPort;
import com.tf.stock.dao.data_source_default.model.entity.catalog.StockTicker;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;

@Slf4j
@Component
public class TossInvestStockNameClient implements StockNameLookupPort, StockTickerCatalogPort {

    private static final List<String> MARKETS = List.of("KOSPI", "KOSDAQ", "KR_ETC", "NASDAQ", "NYSE", "AMEX", "US_ETC");
    private static final Set<String> US_MARKETS = Set.of("NASDAQ", "NYSE", "AMEX", "US_ETC");
    private static final Pattern SYMBOL = Pattern.compile("[A-Z0-9][A-Z0-9.\\-]{0,19}");
    private static final int STOCK_BATCH_SIZE = 200;

    private final RestClient restClient;
    private final TossInvestAccessTokenProvider accessTokenProvider;

    public TossInvestStockNameClient(
            RestClient.Builder restClientBuilder,
            @Value("${stock.toss-invest.base-url}") String baseUrl,
            TossInvestAccessTokenProvider accessTokenProvider
    ) {
        this.restClient = restClientBuilder.clone().baseUrl(baseUrl).build();
        this.accessTokenProvider = accessTokenProvider;
    }

    @Override
    public boolean isConfigured() {
        return accessTokenProvider.isConfigured();
    }

    @Override
    public List<StockTicker> download() {
        try {
            Map<String, StockTicker> listed = new TreeMap<>();
            for (int index = 0; index < MARKETS.size(); index++) {
                if (index > 0) pause(Duration.ofMillis(1100));
                String market = MARKETS.get(index);
                for (JsonNode stock : fetchCatalogPage("/api/v1/stocks/all", "market", market)) {
                    String symbol = stock.path("symbol").asString("").strip().toUpperCase(Locale.ROOT);
                    String name = stock.path("name").asString("").strip();
                    if (SYMBOL.matcher(symbol).matches() && !name.isEmpty()) {
                        listed.putIfAbsent(symbol, new StockTicker(symbol, name, null, market));
                    }
                }
            }
            Map<String, String> englishNames = fetchEnglishNames(listed);
            return listed.values().stream()
                    .map(stock -> new StockTicker(stock.getSymbol(), stock.getName(), englishNames.get(stock.getSymbol()), stock.getMarket()))
                    .toList();
        } catch (RestClientException | IllegalStateException exception) {
            throw new LookupException("Toss Invest stock catalog request failed", exception);
        }
    }

    private Map<String, String> fetchEnglishNames(Map<String, StockTicker> listed) {
        List<String> symbols = listed.values().stream()
                .filter(stock -> US_MARKETS.contains(stock.getMarket()))
                .map(StockTicker::getSymbol)
                .toList();
        Map<String, String> names = new HashMap<>();
        for (int start = 0; start < symbols.size(); start += STOCK_BATCH_SIZE) {
            if (start > 0) pause(Duration.ofMillis(250));
            List<String> batch = symbols.subList(start, Math.min(start + STOCK_BATCH_SIZE, symbols.size()));
            for (JsonNode stock : fetchCatalogPage("/api/v1/stocks", "symbols", String.join(",", batch))) {
                String symbol = stock.path("symbol").asString("").toUpperCase(Locale.ROOT);
                String englishName = stock.path("englishName").asString("").strip();
                if (batch.contains(symbol) && !englishName.isEmpty()) names.put(symbol, englishName);
            }
        }
        return names;
    }

    private JsonNode fetchCatalogPage(String path, String parameter, String value) {
        JsonNode response;
        try {
            response = request(path, parameter, value);
        } catch (HttpClientErrorException.TooManyRequests exception) {
            HttpHeaders headers = exception.getResponseHeaders();
            String retryAfter = headers == null ? null : headers.getFirst(HttpHeaders.RETRY_AFTER);
            long seconds = retryAfter != null && retryAfter.matches("[0-9]{1,2}") ? Long.parseLong(retryAfter) : 2;
            if (seconds > 10) throw exception;
            pause(Duration.ofSeconds(Math.max(1, seconds)));
            response = request(path, parameter, value);
        }
        if (response == null || !response.path("result").isArray()) {
            throw new LookupException("Toss Invest stock catalog response is invalid: " + path);
        }
        return response.path("result");
    }

    private void pause(Duration interval) {
        try {
            Thread.sleep(interval);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new LookupException("Toss Invest stock catalog download was interrupted", exception);
        }
    }

    @Override
    public Optional<String> findName(String symbol) {
        if (!isConfigured()) {
            return Optional.empty();
        }

        try {
            JsonNode response = request("/api/v1/stocks", "symbols", symbol);
            if (response == null || !response.path("result").isArray()) {
                return Optional.empty();
            }

            for (JsonNode stock : response.path("result")) {
                if (symbol.equalsIgnoreCase(stock.path("symbol").asString())) {
                    return displayName(stock);
                }
            }
        } catch (RestClientException | IllegalStateException exception) {
            log.debug("Toss Invest stock name lookup failed for {}: {}", symbol, exception.getClass().getSimpleName());
        }
        return Optional.empty();
    }

    private JsonNode request(String path, String parameter, String value) {
        return restClient.get()
                .uri(uri -> uri.path(path).queryParam(parameter, value).build())
                .accept(MediaType.APPLICATION_JSON)
                .headers(headers -> headers.setBearerAuth(accessTokenProvider.getValidAccessToken()))
                .retrieve()
                .body(JsonNode.class);
    }

    private Optional<String> displayName(JsonNode stock) {
        String koreanName = stock.path("name").asString("").strip();
        String englishName = stock.path("englishName").asString("").strip();
        boolean us = US_MARKETS.contains(stock.path("market").asString(""));
        String name = us ? (englishName.isEmpty() ? koreanName : englishName) : (koreanName.isEmpty() ? englishName : koreanName);
        return name.isEmpty() ? Optional.empty() : Optional.of(name);
    }
}
