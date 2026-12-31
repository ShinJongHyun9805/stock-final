package com.tf.stock.handler.api.v1.au.collect;

import com.tf.stock.common.external.market.UsMarketCalendarLookupPort;
import com.tf.stock.common.external.market.UsMarketSession;
import com.tf.stock.common.external.tossinvest.TossInvestAccessTokenProvider;
import com.tf.stock.common.manager.collect.WatchDailyCollector;
import com.tf.stock.dao.data_source_default.BatchJobDao;
import com.tf.stock.dao.data_source_default.BatchRunDao;
import com.tf.stock.dao.data_source_default.WatchDailyDao.Target;
import com.tf.stock.handler.api.v1.au.collect.V1AuWatchHistoryController.HistoryRequest;
import com.tf.stock.handler.api.v1.au.collect.service.WatchHistoryService;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayDeque;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class WatchHistoryTest {
    private final BatchRunDao runs = mock(BatchRunDao.class);
    private final UsMarketCalendarLookupPort calendar = mock(UsMarketCalendarLookupPort.class);
    private final TossInvestAccessTokenProvider tokens = mock(TossInvestAccessTokenProvider.class);
    private final WatchDailyCollector collector = mock(WatchDailyCollector.class);
    private final ArrayDeque<Runnable> queue = new ArrayDeque<>();
    private final V1AuWatchHistoryController controller = new V1AuWatchHistoryController(
            new WatchHistoryService(runs, calendar, tokens, collector, queue::add));
    private final HistoryRequest request = new HistoryRequest(" amd ");

    @Test
    void handlesOneTickerUnderSharedLockWithoutQuartz() {
        String code = BatchJobDao.WATCH;
        assertThat(controller.history(request).getStatusCode().value()).isEqualTo(409);
        when(tokens.isConfigured()).thenReturn(true);
        OffsetDateTime close = OffsetDateTime.now().minusDays(1);
        LocalDate day = close.toLocalDate();
        when(calendar.findSessions(any())).thenReturn(List.of(new UsMarketSession(day, close),
                new UsMarketSession(day.plusDays(1), close.plusDays(1))));
        Target target = new Target("AMD", day);
        when(collector.historyTargets(any(), eq(day), eq("AMD"))).thenReturn(List.of(target));
        doAnswer(inv -> { inv.<Runnable>getArgument(1).run(); return null; }).when(runs).exclusively(eq(code), any());
        when(runs.start(code, day, 1)).thenReturn(77L);
        when(collector.collectHistory(77L, day, target)).thenReturn("SUCCESS");
        assertThat(controller.history(request).getStatusCode().value()).isEqualTo(202);
        assertThat(controller.history(request).getStatusCode().value()).isEqualTo(409);
        assertThat(queue).hasSize(1);
        queue.remove().run();
        verify(collector).collectHistory(77L, day, target);
        verify(runs).finish(77L, "SUCCESS");
        when(collector.historyTargets(any(), eq(day), eq("AMD"))).thenReturn(List.of());
        assertThat(controller.history(request).getStatusCode().value()).isEqualTo(202);
        queue.remove().run();
        verify(runs, times(1)).start(anyString(), any(), anyInt());
    }
}
