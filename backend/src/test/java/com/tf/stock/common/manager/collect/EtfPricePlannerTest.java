package com.tf.stock.common.manager.collect;

import com.tf.stock.common.exception.InvalidResourceException;
import com.tf.stock.common.external.etf.EtfClosingPriceLookupPort;
import com.tf.stock.common.external.etf.EtfClosingPriceLookupResult;
import com.tf.stock.common.external.market.UsMarketCalendarLookupPort;
import com.tf.stock.common.external.market.UsMarketSession;
import com.tf.stock.dao.data_source_default.EtfPriceDao;
import com.tf.stock.dao.data_source_default.EtfPriceDao.StoredDate;
import com.tf.stock.dao.data_source_default.model.entity.etf.Etf;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class EtfPricePlannerTest {
    private final EtfPriceDao prices = mock(EtfPriceDao.class);
    private final UsMarketCalendarLookupPort calendar = mock(UsMarketCalendarLookupPort.class);
    private final EtfClosingPriceLookupPort candles = mock(EtfClosingPriceLookupPort.class);
    private final EtfPricePlanner planner = new EtfPricePlanner(calendar, prices, candles);
    private final LocalDate fri = LocalDate.of(2026, 12, 11);
    private final LocalDate mon = fri.plusDays(3);
    private final LocalDate tue = fri.plusDays(4);
    private final Etf etf = mock(Etf.class);

    @Test
    void limitsRepairsToLatest200SessionsAndSkipsOlderRowsOnRetry() {
        when(etf.getId()).thenReturn(1L);
        var legacy = java.util.stream.IntStream.range(0, 204)
                .mapToObj(i -> new StoredDate(1L, mon.minusDays(203 - i), i == 0 ? null : mon.minusDays(204 - i)))
                .toList();
        when(prices.findStoredDates(mon.minusDays(9), mon)).thenReturn(legacy.subList(194, 204));
        var start = legacy.get(4).tradeDate();
        when(prices.findRecentTradeDates(mon.minusDays(1), 199)).thenReturn(
                legacy.subList(4, 203).stream().map(StoredDate::tradeDate).toList());
        when(prices.findIncompleteDates(start, mon)).thenReturn(legacy.subList(4, 204))
                .thenReturn(List.of(legacy.get(4), legacy.get(7))).thenReturn(List.of());
        var plan = planner.plan(List.of(etf), mon, 1, false);
        assertThat(plan.dates()).hasSize(200).startsWith(start);
        assertThat(plan.ranges()).containsExactly(new EtfPricePlanner.Range(etf, mon, 200));
        assertThat(planner.plan(List.of(etf), mon, 1, false).ranges()).containsExactly(
                new EtfPricePlanner.Range(etf, start, 1),
                new EtfPricePlanner.Range(etf, legacy.get(7).tradeDate(), 1));
        assertThat(planner.plan(List.of(etf), mon, 1, false).ranges()).isEmpty();
        verifyNoInteractions(calendar, candles);
    }

    @Test
    void includesNewSessionInSingleRequestForEachOf27Etfs() {
        var etfs = java.util.stream.LongStream.rangeClosed(1, 27).mapToObj(id -> {
            var target = mock(Etf.class);
            when(target.getId()).thenReturn(id);
            return target;
        }).toList();
        var history = java.util.stream.IntStream.rangeClosed(1, 199).mapToObj(i -> tue.minusDays(200 - i)).toList();
        var rows = etfs.stream().flatMap(e -> history.stream()
                .map(d -> new StoredDate(e.getId(), d, d.minusDays(1)))).toList();
        when(calendar.findSessions(tue)).thenReturn(List.of(session(mon), session(tue)));
        when(prices.findStoredDates(tue.minusDays(27), tue)).thenReturn(rows);
        when(prices.findRecentTradeDates(tue.minusDays(10), 190)).thenReturn(history.subList(0, 190));
        when(prices.findIncompleteDates(history.getFirst(), tue)).thenReturn(rows);
        var plan = planner.plan(etfs, tue, 10, false);
        assertThat(plan.ranges()).hasSize(27).containsExactlyElementsOf(
                etfs.stream().map(e -> new EtfPricePlanner.Range(e, tue, 200)).toList());
        verifyNoInteractions(candles);
    }

    @Test
    void usesStoredLinksAndOnlyRequestsTuesday() {
        when(etf.getId()).thenReturn(1L);
        when(prices.findStoredDates(tue.minusDays(13), tue)).thenReturn(List.of(
                new StoredDate(1L, mon, fri), new StoredDate(1L, fri, fri.minusDays(1))));
        when(calendar.findSessions(tue)).thenReturn(List.of(session(mon), session(tue)));
        var plan = planner.plan(List.of(etf), tue, 3, false);
        assertThat(plan.dates()).containsExactly(fri.minusDays(1), fri, mon, tue);
        assertThat(plan.ranges()).containsExactly(new EtfPricePlanner.Range(etf, tue, 1));
        verify(calendar, only()).findSessions(tue);
        verifyNoInteractions(candles);
    }

    @Test
    void emptyFridayCalendarKeepsFridayEvenWhenMissingForAllEtfs() {
        when(etf.getId()).thenReturn(1L);
        when(prices.findStoredDates(tue.minusDays(13), tue)).thenReturn(List.of(
                new StoredDate(1L, tue, mon), new StoredDate(1L, mon, fri)));
        when(calendar.findSessions(fri)).thenReturn(List.of());
        when(candles.findRecentDailyClosingPrices("TOSSINVEST", "SPY", fri, 2))
                .thenReturn(List.of(bar(fri), bar(fri.minusDays(1))));
        var plan = planner.plan(List.of(etf), tue, 3, false);
        assertThat(plan.dates()).containsExactly(fri.minusDays(1), fri, mon, tue);
        assertThat(plan.ranges()).containsExactly(new EtfPricePlanner.Range(etf, fri, 1));
    }

    @Test
    void failsClosedWhenReferenceDatesAreStale() {
        when(calendar.findSessions(fri)).thenReturn(List.of(session(fri)));
        when(candles.findRecentDailyClosingPrices("TOSSINVEST", "SPY", fri, 2))
                .thenReturn(List.of(bar(fri.minusDays(2)), bar(fri.minusDays(1))));
        assertThatThrownBy(() -> planner.plan(List.of(etf), fri, 1, false))
                .isInstanceOf(InvalidResourceException.class);
    }

    private UsMarketSession session(LocalDate date) {
        return new UsMarketSession(date, OffsetDateTime.now());
    }

    private EtfClosingPriceLookupResult bar(LocalDate date) {
        return new EtfClosingPriceLookupResult("SPY", date, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, 1L, "USD");
    }
}
