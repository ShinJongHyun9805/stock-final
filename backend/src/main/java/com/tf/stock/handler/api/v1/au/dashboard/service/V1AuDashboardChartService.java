package com.tf.stock.handler.api.v1.au.dashboard.service;

import com.tf.stock.common.exception.InvalidResourceException;
import com.tf.stock.common.external.dashboard.DailyCandleLookupPort;
import com.tf.stock.common.external.dashboard.LiveChartFeedPort;
import com.tf.stock.common.external.dashboard.StockNameLookupPort;
import com.tf.stock.common.model.chart.DailyCandle;
import com.tf.stock.common.model.chart.LiveChartEvent;
import com.tf.stock.handler.api.v1.au.dashboard.dto.ResDashboardGetStockName;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class V1AuDashboardChartService {

    private static final Pattern SYMBOL = Pattern.compile("[A-Z0-9][A-Z0-9.\\-]{0,19}");
    private static final Pattern KOREAN_SYMBOL = Pattern.compile("[0-9][A-Z0-9]{5}");
    private static final ZoneId KOREA = ZoneId.of("Asia/Seoul");
    private static final ZoneId US = ZoneId.of("America/New_York");
    private static final int HISTORY_LENGTH = 360;

    private final DailyCandleLookupPort candleLookup;
    private final StockNameLookupPort stockNameLookup;
    private final V1AuDashboardTickerService stockTickerService;
    private final LiveChartFeedPort liveChartFeed;

    public List<DailyCandle> getDailyCandles(final String input) {
        String symbol = normalizeSymbol(input);
        LocalDate lastCompletedDate = LocalDate.now(exchangeZone(symbol)).minusDays(1);
        return candleLookup.findDailyCandles(symbol, lastCompletedDate, HISTORY_LENGTH);
    }

    public LiveChartEvent.MinuteSnapshot getMinuteCandles(final String input, final int minutes) {
        validateMinutes(minutes);
        long requestedAt = System.currentTimeMillis();
        return new LiveChartEvent.MinuteSnapshot(candleLookup.findMinuteCandles(normalizeSymbol(input), minutes, HISTORY_LENGTH), requestedAt);
    }

    private void validateMinutes(final int minutes) {
        if (minutes != 1 && minutes != 3 && minutes != 5) throw new InvalidResourceException("1분봉, 3분봉, 5분봉을 선택해 주세요.");
    }

    /** Opens the live chart for a normalized Toss stock symbol. */
    public Runnable watchLiveChart(final String input, final int minutes, final long since, final Consumer<LiveChartEvent> events) {
        String symbol = normalizeSymbol(input);
        if (minutes != 0) validateMinutes(minutes);
        return liveChartFeed.watch(symbol, exchangeZone(symbol), minutes, since, events);
    }

    /** Determines the exchange day from the same symbol format used by historical candles. */
    private ZoneId exchangeZone(final String symbol) {
        return KOREAN_SYMBOL.matcher(symbol).matches() ? KOREA : US;
    }

    public ResDashboardGetStockName getStockName(final String input) {
        String symbol = normalizeSymbol(input);
        return new ResDashboardGetStockName(stockTickerService.findDisplayName(symbol)
                .or(() -> stockNameLookup.findName(symbol)).orElse(null));
    }

    private String normalizeSymbol(final String input) {
        String symbol = input.strip().toUpperCase(Locale.ROOT);
        if (!SYMBOL.matcher(symbol).matches()) {
            throw new InvalidResourceException("국내 종목 코드 또는 미국 티커를 입력해 주세요.");
        }
        return symbol;
    }
}
