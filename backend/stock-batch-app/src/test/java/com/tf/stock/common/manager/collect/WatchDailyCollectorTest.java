package com.tf.stock.common.manager.collect;

import com.tf.stock.batch.job.common.abstracts.BatchTask.Mode;
import com.tf.stock.dao.data_source_default.BatchRunDao;
import com.tf.stock.dao.data_source_default.WatchDailyDao;
import com.tf.stock.dao.data_source_default.WatchDailyDao.Target;
import com.tf.stock.batch.job.watch_daily.WatchDailyJob;
import com.tf.stock.batch.service.BatchJobExecutor;
import com.tf.stock.common.external.etf.EtfClosingPriceLookupException;
import com.tf.stock.common.external.etf.EtfClosingPriceLookupPort;
import com.tf.stock.common.external.etf.EtfClosingPriceLookupResult;
import com.tf.stock.common.external.market.UsMarketCalendarLookupPort;
import com.tf.stock.common.external.market.UsMarketSession;
import com.tf.stock.common.external.tossinvest.TossInvestAccessTokenProvider;
import com.tf.stock.common.manager.collect.HistoryPacer;
import com.tf.stock.dao.data_source_default.BatchJobDao;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClientResponseException;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class WatchDailyCollectorTest {
    private final HistoryPacer pacer = mock(HistoryPacer.class);
    private final WatchDailyDao dao = mock(WatchDailyDao.class);
    private final EtfClosingPriceLookupPort port = mock(EtfClosingPriceLookupPort.class);
    private final BatchJobDao jobs = mock(BatchJobDao.class);
    private final WatchDailyCollector collector = new WatchDailyCollector(dao, port, pacer, jobs);

    WatchDailyCollectorTest() throws InterruptedException {
        when(pacer.request(any(Duration.class), any())).thenAnswer(call -> call.<java.util.function.Supplier<?>>getArgument(1).get());
        when(jobs.enabled(BatchJobDao.WATCH)).thenReturn(true);
    }
    private final LocalDate end = LocalDate.of(2026, 12, 29);

    private EtfClosingPriceLookupResult candle(LocalDate day) {
        return new EtfClosingPriceLookupResult("AMD", day, BigDecimal.ONE, BigDecimal.TEN,
                BigDecimal.ONE, BigDecimal.TEN, 100L, "USD");
    }

    @Test
    void historyFillsOlderDatesEvenWithLatestCloseAndClipsAtTwoYears() throws Exception {
        LocalDate start = end.minusYears(2);
        List<EtfClosingPriceLookupResult> page = end.minusDays(199).datesUntil(end.plusDays(1)).map(this::candle).toList();
        when(port.findRecentDailyClosingPrices("TOSSINVEST", "AMD", end, 200)).thenReturn(page);
        when(port.findRecentDailyClosingPrices("TOSSINVEST", "AMD", end.minusDays(200), 200))
                .thenReturn(List.of(candle(start.minusDays(1)), candle(start)));
        assertThat(collector.collectHistory(1, end, new Target("AMD", end))).isEqualTo("SUCCESS");
        verify(dao).saveHistory(eq(1L), argThat(rows -> rows.size() == 201 && rows.containsAll(page)
                && rows.contains(candle(start))));
        verify(pacer, times(2)).request(eq(Duration.ofSeconds(30)), any());
        verify(port, times(2)).findRecentDailyClosingPrices(any(), any(), any(), eq(200));
    }

    @Test
    void historyStopsOnSecondPageLimitWithoutMarkingSymbolComplete() throws Exception {
        List<EtfClosingPriceLookupResult> page = end.minusDays(199).datesUntil(end.plusDays(1)).map(this::candle).toList();
        when(port.findRecentDailyClosingPrices(any(), any(), any(), anyInt())).thenReturn(page)
                .thenThrow(new EtfClosingPriceLookupException("limited",
                        new RestClientResponseException("limited", 429, "", null, null, null)));
        List<Target> targets = List.of(new Target("AMD", null), new Target("NVDA", null));
        assertThat(collector.collectHistory(1, end, targets.getFirst())).isEqualTo("RATE_LIMITED");
        verify(dao).fail(1, "AMD", "HTTP 429");
        verify(dao, never()).saveHistory(anyLong(), any());
        verify(pacer, times(2)).request(eq(Duration.ofSeconds(30)), any());
        verify(port, never()).findRecentDailyClosingPrices(any(), eq("NVDA"), any(), anyInt());
    }

    @Test
    void boHistoryFetchesAllPagesWithoutReadingBatchSwitch() throws Exception {
        List<EtfClosingPriceLookupResult> page = end.minusDays(199).datesUntil(end.plusDays(1)).map(this::candle).toList();
        when(port.findRecentDailyClosingPrices("TOSSINVEST", "AMD", end, 200)).thenReturn(page);
        when(jobs.enabled(BatchJobDao.WATCH)).thenReturn(false);
        LocalDate next = end.minusDays(200);
        when(port.findRecentDailyClosingPrices("TOSSINVEST", "AMD", next, 200))
                .thenReturn(List.of(candle(next)));
        assertThat(collector.collectHistory(1, end, new Target("AMD", null))).isEqualTo("SUCCESS");
        verifyNoInteractions(jobs);
        verify(port, times(2)).findRecentDailyClosingPrices(any(), any(), any(), eq(200));
        verify(dao).saveHistory(eq(1L), argThat(rows -> rows.size() == 201));
    }

    @Test
    void fullPageDoesNotTriggerAnotherRequestEvenAfterLongGap() throws Exception {
        var page = end.minusDays(199).datesUntil(end.plusDays(1)).map(this::candle).toList();
        when(port.findRecentDailyClosingPrices("TOSSINVEST", "AMD", end, 200)).thenReturn(page);
        var order = inOrder(pacer, port);
        for (var target : List.of(new Target("AMD", null), new Target("AMD", end.minusYears(1)))) {
            assertThat(collector.load(target, end, true)).containsExactlyElementsOf(page);
            order.verify(pacer).request(eq(Duration.ofSeconds(5)), any());
            order.verify(port).findRecentDailyClosingPrices("TOSSINVEST", "AMD", end, 200);
        }
        verifyNoMoreInteractions(port, pacer);
    }

    @Test
    void shortListingHistoryIsSavedWithoutPaging() throws Exception {
        when(port.findRecentDailyClosingPrices("TOSSINVEST", "AMD", end, 200)).thenReturn(List.of(candle(end)));
        assertThat(collector.load(new Target("AMD", null), end, true)).containsExactly(candle(end));
        verify(port).findRecentDailyClosingPrices("TOSSINVEST", "AMD", end, 200);
        verifyNoMoreInteractions(port);
    }

    @Test
    void incrementalLoadSkipsWeekendAndRefusesStaleClose() throws Exception {
        var monday = end.minusDays(1);
        var target = new Target("AMD", monday.minusDays(3));
        var friday = candle(target.lastDate());
        when(port.findRecentDailyClosingPrices("TOSSINVEST", "AMD", monday, 3))
                .thenReturn(List.of(friday, candle(monday))).thenReturn(List.of(friday));
        assertThat(collector.load(target, monday, true)).containsExactly(candle(monday));
        assertThatThrownBy(() -> collector.load(target, monday, true)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void rateLimitStopsBeforeSecondSymbol() throws Exception {
        when(dao.missing(end, end)).thenReturn(List.of(new Target("AMD", null), new Target("NVDA", null)));
        when(port.findRecentDailyClosingPrices(any(), any(), any(), anyInt())).thenThrow(
                new EtfClosingPriceLookupException("limited",
                        new RestClientResponseException("limited", 429, "", null, null, null)));
        var status = collector.collect(0, end, dao.missing(end, end), false);
        verify(dao).fail(0, "AMD", "HTTP 429");
        assertThat(status).isEqualTo("RATE_LIMITED");
        verify(port, times(1)).findRecentDailyClosingPrices(any(), any(), any(), anyInt());
        verify(pacer).request(eq(Duration.ofSeconds(5)), any());
        verify(dao, never()).save(anyLong(), any());
    }

    @Test
    void scheduledRunUsesJustClosedNewYorkDayForNewSymbol() {
        var market = mock(UsMarketCalendarLookupPort.class);
        var tokens = mock(TossInvestAccessTokenProvider.class);
        var day = LocalDate.of(2026, 12, 30);
        var due = OffsetDateTime.parse("2026-12-31T06:05+09:00");
        when(tokens.isConfigured()).thenReturn(true);
        when(market.findSessions(day)).thenReturn(List.of(
                new UsMarketSession(day, OffsetDateTime.parse("2026-12-30T16:00-05:00"))));
        when(dao.missing(due.toLocalDate(), day)).thenReturn(List.of(new Target("AMD", null)));
        when(port.findRecentDailyClosingPrices("TOSSINVEST", "AMD", day, 1)).thenReturn(List.of(candle(day)));
        var plan = new WatchDailyJob(market, tokens, collector).prepare(due.toInstant(), Mode.SCHEDULED).orElseThrow();
        assertThat(plan.execute().apply(1L)).isEqualTo("SUCCESS");
        verify(port).findRecentDailyClosingPrices("TOSSINVEST", "AMD", day, 1);
        verifyNoMoreInteractions(port);
        verify(dao).save(1L, List.of(candle(day)));
    }

    @Test
    void scheduledRunNeverBackfillsOrAcceptsEarlierBar() {
        var targets = List.of(new Target("AMD", end.minusYears(1)));
        when(port.findRecentDailyClosingPrices("TOSSINVEST", "AMD", end, 1))
                .thenReturn(List.of(candle(end.minusDays(1))));
        assertThat(collector.collect(1, end, targets, false)).isEqualTo("PARTIAL_FAILED");
        verify(port).findRecentDailyClosingPrices("TOSSINVEST", "AMD", end, 1);
        verify(dao, never()).save(anyLong(), any());
    }

    @Test
    void onlyRunsFiveMinutesAfterActualClose() {
        for (String close : List.of("2026-07-06T16:00-04:00", "2026-11-27T13:00-05:00", "2026-12-29T16:00-05:00")) {
            var session = OffsetDateTime.parse(close);
            var market = mock(UsMarketCalendarLookupPort.class);
            var tokens = mock(TossInvestAccessTokenProvider.class);
            var worker = mock(WatchDailyCollector.class);
            when(tokens.isConfigured()).thenReturn(true);
            when(market.findSessions(session.toLocalDate())).thenReturn(List.of(new UsMarketSession(session.toLocalDate(), session)));
            WatchDailyJob schedule = new WatchDailyJob(market, tokens, worker);
            var due = session.toInstant().plusSeconds(300);
            assertThat(schedule.prepare(due.minusSeconds(1), Mode.SCHEDULED)).isEmpty();
            verifyNoInteractions(worker);
            assertThat(schedule.prepare(due, Mode.SCHEDULED).orElseThrow().date()).isEqualTo(session.toLocalDate());
            assertThat(schedule.prepare(due.plusSeconds(60), Mode.SCHEDULED)).isEmpty();
            assertThat(schedule.prepare(due.plusSeconds(60), Mode.MANUAL)).isPresent();
            verify(worker, times(2)).targets(any(), eq(session.toLocalDate()));
        }
    }

    @Test
    void disabledJobDoesNotCallCalendarOrPriceService() {
        var market = mock(UsMarketCalendarLookupPort.class);
        var tokens = mock(TossInvestAccessTokenProvider.class);
        when(jobs.enabled(BatchJobDao.WATCH)).thenReturn(false);
        WatchDailyJob job = new WatchDailyJob(market, tokens, collector);
        var executor = new BatchJobExecutor(List.of(job), jobs,
                mock(BatchRunDao.class));
        executor.execute(job.code(), java.time.Instant.now(), Mode.SCHEDULED);
        verifyNoInteractions(market, tokens, port, dao);
    }

    @Test
    void stopDuringPacingSkipsSecondCallAndPreservesFirst() throws Exception {
        when(dao.missing(end, end)).thenReturn(List.of(new Target("AMD", null), new Target("NVDA", null)));
        when(port.findRecentDailyClosingPrices("TOSSINVEST", "AMD", end, 1)).thenReturn(List.of(candle(end)));
        when(jobs.enabled(BatchJobDao.WATCH)).thenReturn(true, false);
        var status = collector.collect(0, end, dao.missing(end, end), false);
        verify(dao).save(0, List.of(candle(end)));
        assertThat(status).isEqualTo("INTERRUPTED");
        verify(port, times(1)).findRecentDailyClosingPrices(any(), any(), any(), anyInt());
        verify(dao, never()).fail(anyLong(), any(), any());
    }
}
