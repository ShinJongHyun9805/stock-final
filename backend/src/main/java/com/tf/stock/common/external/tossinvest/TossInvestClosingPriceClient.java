package com.tf.stock.common.external.tossinvest;

import com.tf.stock.common.external.dashboard.DailyCandleLookupPort;
import com.tf.stock.common.external.etf.EtfClosingPriceLookupException;
import com.tf.stock.common.external.etf.EtfClosingPriceLookupPort;
import com.tf.stock.common.external.etf.EtfClosingPriceLookupResult;
import com.tf.stock.common.model.chart.DailyCandle;
import com.tf.stock.common.model.chart.MinuteCandle;
import java.math.BigDecimal;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import lombok.extern.slf4j.Slf4j;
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
@Slf4j
public class TossInvestClosingPriceClient implements EtfClosingPriceLookupPort, DailyCandleLookupPort {

    private static final String PROVIDER = "TOSSINVEST";
    private static final String PROVIDER_ALIAS = "TOSS";
    private static final int MAX_CANDLE_COUNT = 200;
    private static final ZoneId US_MARKET_ZONE = ZoneId.of("America/New_York");

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final TossInvestAccessTokenProvider accessTokenProvider;
    private final String baseUrl;

    public TossInvestClosingPriceClient(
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
     * 토스 캔들 차트 API에서 기준일 이하의 최근 일봉 OHLCV을 여러 건 조회한다.
     */
    @Override
    public List<EtfClosingPriceLookupResult> findRecentDailyClosingPrices(
            String provider,
            String providerSymbol,
            LocalDate toDate,
            int count
    ) {
        // API 요청에 사용할 심볼은 providerSymbol 기준으로 대문자 정규화한다.
        String symbol = normalizeSymbol(providerSymbol);

        // 이 adapter가 처리할 provider가 아니면 다른 port가 처리할 수 있도록 빈 결과를 반환한다.
        if (!supports(provider)) {
            return List.of();
        }

        // 미국 ETF는 지정한 거래일 말까지의 일봉만 요청한다.
        String before = toDate == null ? null : toDate.atTime(23, 59, 59)
                .atZone(US_MARKET_ZONE).toInstant().toString();
        JsonNode candles = fetchCandlePage(symbol, "1d", Math.min(count, MAX_CANDLE_COUNT), before).path("candles");
        if (candles.isEmpty()) {
            throw new EtfClosingPriceLookupException("Toss candles response has no candles. symbol=" + symbol);
        }

        List<EtfClosingPriceLookupResult> results = new ArrayList<>();
        for (JsonNode candle : candles) {
            BigDecimal closePrice = decimalOrNull(candle.path("closePrice").asString());
            Long volume = longOrNull(candle.path("volume").asString());
            LocalDate tradeDate = tradeDateOrNull(candle.path("timestamp").asString());
            if (closePrice != null && volume != null && tradeDate != null && !isAfterToDate(tradeDate, toDate)) {
                results.add(new EtfClosingPriceLookupResult(
                        symbol, tradeDate,
                        decimalOrNull(candle.path("openPrice").asString()),
                        decimalOrNull(candle.path("highPrice").asString()),
                        decimalOrNull(candle.path("lowPrice").asString()),
                        closePrice, volume, candle.path("currency").asString()
                ));
            }
        }
        if (results.isEmpty()) {
            throw new EtfClosingPriceLookupException(
                    "Toss candles response has no valid candles. symbol=%s, toDate=%s".formatted(symbol, toDate)
            );
        }
        return results.stream().sorted(Comparator.comparing(EtfClosingPriceLookupResult::tradeDate)).toList();
    }

    /** 토스의 페이지 커서로 과거 일봉을 이어 받아 날짜 중복을 제거한다. */
    @Override
    public List<DailyCandle> findDailyCandles(String symbol, LocalDate toDate, int count) {
        TreeMap<LocalDate, DailyCandle> results = new TreeMap<>();
        int maxPages = Math.max(1, Math.ceilDiv(count, MAX_CANDLE_COUNT - 1));
        String before = null;
        try {
            for (int pageIndex = 0; pageIndex < maxPages; pageIndex++) {
                int limit = requestCount(count - results.size(), toDate != null || before != null);
                JsonNode page = fetchCandlePage(symbol, "1d", limit, before);
                page.path("candles").forEach(candle -> addCandle(results, candle, toDate));

                String nextBefore = page.path("nextBefore").asString("");
                if (results.size() >= count || nextBefore.isBlank() || nextBefore.equals(before)) break;
                before = nextBefore;
            }
        } catch (EtfClosingPriceLookupException exception) {
            if (results.isEmpty()) throw new DailyCandleLookupPort.LookupException(exception);
            log.warn("Toss 이전 일봉 조회에 실패해 최근 일봉 {}개를 반환합니다. symbol={}", results.size(), symbol);
        }
        int skip = Math.max(0, results.size() - count);
        return results.values().stream().skip(skip).toList();
    }

    /** 완전한 OHLCV 봉만 남기고 페이지 경계에서 반복된 날짜는 첫 기록을 유지한다. */
    private void addCandle(Map<LocalDate, DailyCandle> results, JsonNode candle, LocalDate toDate) {
        LocalDate tradeDate = tradeDateOrNull(candle.path("timestamp").asString());
        BigDecimal open = decimalOrNull(candle.path("openPrice").asString());
        BigDecimal high = decimalOrNull(candle.path("highPrice").asString());
        BigDecimal low = decimalOrNull(candle.path("lowPrice").asString());
        BigDecimal close = decimalOrNull(candle.path("closePrice").asString());
        Long volume = longOrNull(candle.path("volume").asString());
        if (tradeDate != null && !isAfterToDate(tradeDate, toDate)
                && open != null && high != null && low != null && close != null && volume != null) {
            results.putIfAbsent(tradeDate, new DailyCandle(tradeDate, open, high, low, close, volume,
                    candle.path("currency").asString()));
        }
    }

    @Override
    public List<MinuteCandle> findMinuteCandles(String symbol, int minutes, int count) {
        // Read beyond the oldest requested bucket so a page boundary cannot truncate its open or volume.
        int required = minutes * (count + 1);
        TreeMap<Instant, MinuteCandle> rows = new TreeMap<>();
        String before = null;
        try {
            while (rows.size() < required) {
                int previousSize = rows.size();
                int limit = requestCount(required - rows.size(), before != null);
                JsonNode page = fetchMinutePage(symbol, limit, before);
                page.path("candles").forEach(node -> {
                    MinuteCandle row = minuteCandle(node);
                    if (row != null) rows.putIfAbsent(row.timestamp(), row);
                });
                String next = page.path("nextBefore").asString("");
                if (rows.size() == previousSize || next.isBlank() || next.equals(before)) break;
                before = next;
            }
        } catch (EtfClosingPriceLookupException exception) {
            throw new DailyCandleLookupPort.LookupException(exception);
        }
        TreeMap<Instant, MinuteCandle> buckets = new TreeMap<>();
        long seconds = minutes * 60L;
        for (MinuteCandle row : rows.values()) {
            long epoch = row.timestamp().getEpochSecond();
            Instant start = Instant.ofEpochSecond(epoch - Math.floorMod(epoch, seconds));
            buckets.merge(start, row.startingAt(start), MinuteCandle::append);
        }
        return buckets.values().stream().skip(Math.max(0, buckets.size() - count)).toList();
    }

    private JsonNode fetchMinutePage(String symbol, int count, String before) {
        try {
            return fetchCandlePage(symbol, "1m", count, before);
        } catch (EtfClosingPriceLookupException failure) {
            // Keep the cursor when the next page hits the chart bucket's short refill window.
            if (!(failure.getCause() instanceof RestClientResponseException response)
                    || response.getStatusCode().value() != 429) throw failure;
            HttpHeaders headers = response.getResponseHeaders();
            String delay = headers == null ? null : headers.getFirst(HttpHeaders.RETRY_AFTER);
            if (delay != null && !delay.matches("[0-5]")) throw failure;
            try {
                Thread.sleep(Duration.ofSeconds(delay == null ? 1 : Math.max(1, Integer.parseInt(delay))));
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                throw failure;
            }
            return fetchCandlePage(symbol, "1m", count, before);
        }
    }

    private MinuteCandle minuteCandle(JsonNode node) {
        BigDecimal open = decimalOrNull(node.path("openPrice").asString());
        BigDecimal high = decimalOrNull(node.path("highPrice").asString());
        BigDecimal low = decimalOrNull(node.path("lowPrice").asString());
        BigDecimal close = decimalOrNull(node.path("closePrice").asString());
        BigDecimal volume = decimalOrNull(node.path("volume").asString());
        if (open == null || high == null || low == null || close == null || volume == null) return null;
        try {
            // Toss timestamps its 1m rows at the exclusive end. Vela and trade buckets use the open.
            Instant end = OffsetDateTime.parse(node.path("timestamp").asString("")).toInstant();
            return new MinuteCandle(end.minusSeconds(60), end, open, high, low, close, volume, node.path("currency").asString());
        } catch (DateTimeParseException exception) {
            return null;
        }
    }

    /** 수정주가 한 페이지를 조회하고 토스의 다음 페이지 커서를 함께 반환한다. */
    private JsonNode fetchCandlePage(String symbol, String interval, int count, String before) {
        if (symbol.isBlank()) {
            throw new EtfClosingPriceLookupException("Toss candles lookup failed. providerSymbol is blank");
        }
        if (count <= 0) {
            throw new EtfClosingPriceLookupException("Toss candles lookup failed. invalid count=" + count + ", symbol=" + symbol);
        }
        if (!accessTokenProvider.isConfigured()) {
            throw new EtfClosingPriceLookupException("Toss candles lookup failed. access token configuration is missing. symbol=" + symbol);
        }

        try {
            UriComponentsBuilder uriBuilder = UriComponentsBuilder.fromUriString(baseUrl)
                    .path("/api/v1/candles")
                    .queryParam("symbol", symbol)
                    .queryParam("interval", interval)
                    .queryParam("count", count)
                    .queryParam("adjusted", true);
            if (before != null) {
                // URI 변수로 인코딩해야 시간대 오프셋의 '+'가 '%2B'로 전달된다.
                uriBuilder.queryParam("before", "{before}").uriVariables(Map.of("before", before));
            }
            URI uri = uriBuilder.encode().build().toUri();

            // 토스 Open API는 Bearer 토큰 인증이 필요하므로 토큰 provider에서 유효 토큰을 받아 붙인다.
            String responseBody = restClient.get()
                    .uri(uri)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessTokenProvider.getValidAccessToken())
                    .retrieve()
                    .body(String.class);

            JsonNode page = objectMapper.readTree(responseBody).path("result");
            if (!page.path("candles").isArray()) {
                throw new EtfClosingPriceLookupException("Toss candles response missing candles array. symbol=" + symbol);
            }
            return page;
        } catch (EtfClosingPriceLookupException exception) {
            throw exception;
        } catch (RestClientResponseException exception) {
            throw new EtfClosingPriceLookupException(
                    "Toss candles API failed. symbol=%s, status=%s, body=%s".formatted(
                            symbol,
                            exception.getStatusCode().value(),
                            summarizeBody(exception.getResponseBodyAsString())
                    ),
                    exception
            );
        } catch (Exception exception) {
            throw new EtfClosingPriceLookupException(
                    "Toss candles API request failed. symbol=%s, message=%s".formatted(symbol, exception.getMessage()),
                    exception
            );
        }
    }

    private boolean isAfterToDate(LocalDate tradeDate, LocalDate toDate) {
        // toDate가 없으면 최신 조회이므로 날짜 필터를 적용하지 않는다.
        return toDate != null && tradeDate.isAfter(toDate);
    }

    /** 장중 미완료 봉이나 페이지 경계 중복을 고려해 최대 한 봉을 더 요청한다. */
    private int requestCount(int count, boolean reserveExtraBar) {
        if (reserveExtraBar && count > 0 && count < MAX_CANDLE_COUNT) return count + 1;
        return Math.min(count, MAX_CANDLE_COUNT);
    }

    private boolean supports(String provider) {
        // DB에는 TOSSINVEST를 저장하지만 짧은 별칭 TOSS도 허용한다.
        return PROVIDER.equalsIgnoreCase(provider) || PROVIDER_ALIAS.equalsIgnoreCase(provider);
    }

    private String normalizeSymbol(String symbol) {
        // 토스 심볼 요청 형식에 맞춰 공백 제거와 대문자 변환을 수행한다.
        return symbol == null ? "" : symbol.trim().toUpperCase();
    }

    private BigDecimal decimalOrNull(String value) {
        // 빈 값 또는 숫자 형식이 아닌 값은 저장 불가능한 candle로 취급되게 null을 반환한다.
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private Long longOrNull(String value) {
        // 거래량은 정수형 숫자로만 저장한다.
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private LocalDate tradeDateOrNull(String value) {
        // 토스 timestamp는 ISO offset date-time 형식이므로 OffsetDateTime으로 파싱한 뒤 날짜만 사용한다.
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return OffsetDateTime.parse(value).toLocalDate();
        } catch (Exception exception) {
            return null;
        }
    }

    private String removeTrailingSlash(String value) {
        // 설정값이 비어 있으면 공식 Open API 주소를 기본값으로 사용한다.
        if (value == null || value.isBlank()) {
            return "https://openapi.tossinvest.com";
        }
        return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }

    private String summarizeBody(String body) {
        if (body == null || body.isBlank()) {
            return "";
        }
        String normalized = body.replaceAll("\\s+", " ").trim();
        if (normalized.length() <= 300) {
            return normalized;
        }
        return normalized.substring(0, 300) + "...";
    }
}
