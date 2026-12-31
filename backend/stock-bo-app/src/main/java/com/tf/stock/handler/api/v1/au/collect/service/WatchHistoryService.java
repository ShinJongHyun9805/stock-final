package com.tf.stock.handler.api.v1.au.collect.service;

import com.tf.stock.common.external.market.UsMarketCalendarLookupPort;
import com.tf.stock.common.external.market.UsMarketSession;
import com.tf.stock.common.external.tossinvest.TossInvestAccessTokenProvider;
import com.tf.stock.common.manager.collect.WatchDailyCollector;
import com.tf.stock.dao.data_source_default.BatchJobDao;
import com.tf.stock.dao.data_source_default.BatchRunDao;
import com.tf.stock.dao.data_source_default.WatchDailyDao.Target;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class WatchHistoryService {
    private final BatchRunDao runs;
    private final UsMarketCalendarLookupPort calendar;
    private final TossInvestAccessTokenProvider tokens;
    private final WatchDailyCollector collector;
    private final Executor executor;
    private final AtomicBoolean busy = new AtomicBoolean();

    public WatchHistoryService(BatchRunDao runs, UsMarketCalendarLookupPort calendar,
            TossInvestAccessTokenProvider tokens, WatchDailyCollector collector,
            @Qualifier("etfPriceCollectionExecutor") Executor executor) {
        this.runs = runs;
        this.calendar = calendar;
        this.tokens = tokens;
        this.collector = collector;
        this.executor = executor;
    }

    public boolean start(String ticker) {
        if (!tokens.isConfigured() || !busy.compareAndSet(false, true)) {
            return false;
        }
        try {
            executor.execute(() -> {
                try {
                    runs.exclusively(BatchJobDao.WATCH, () -> collect(ticker, Instant.now()));
                } catch (RuntimeException error) {
                    log.error("대표주 과거 수집 오류 ticker={} type={}", ticker, error.getClass().getSimpleName());
                } finally {
                    busy.set(false);
                }
            });
            return true;
        } catch (RuntimeException error) {
            busy.set(false);
            throw error;
        }
    }

    private void collect(String ticker, Instant now) {
        LocalDate today = now.atZone(ZoneId.of("America/New_York")).toLocalDate();
        LocalDate through = calendar.findSessions(today).stream()
                .filter(session -> session.regularMarketEndAt() != null)
                .filter(session -> !session.regularMarketEndAt().plusMinutes(5).toInstant().isAfter(now))
                .map(UsMarketSession::marketDate).max(Comparator.naturalOrder()).orElse(null);
        if (through == null) {
            log.warn("대표주 마감 거래일 확인 실패 ticker={}", ticker);
            return;
        }
        LocalDate roster = now.atZone(ZoneId.of("Asia/Seoul")).toLocalDate();
        List<Target> targets = collector.historyTargets(roster, through, ticker);
        if (targets.size() != 1 || !ticker.equals(targets.getFirst().symbol())) return;
        long run = runs.start(BatchJobDao.WATCH, through, 1);
        String status = "FAILED";
        try {
            status = collector.collectHistory(run, through, targets.getFirst());
        } finally {
            runs.finish(run, status);
        }
    }
}
