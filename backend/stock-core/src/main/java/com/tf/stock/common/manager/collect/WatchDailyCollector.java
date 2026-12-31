package com.tf.stock.common.manager.collect;

import com.tf.stock.dao.data_source_default.WatchDailyDao;
import com.tf.stock.dao.data_source_default.WatchDailyDao.Target;
import com.tf.stock.common.external.etf.EtfClosingPriceLookupPort;
import com.tf.stock.common.external.etf.EtfClosingPriceLookupResult;
import com.tf.stock.dao.data_source_default.BatchJobDao;
import java.time.Duration;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientResponseException;

@Service
@RequiredArgsConstructor
@Slf4j
public class WatchDailyCollector {
    private static final int MAX_BARS = 200;
    private final WatchDailyDao dao;
    private final EtfClosingPriceLookupPort prices;
    private final HistoryPacer pacer;
    private final BatchJobDao jobs;

    private enum RequestSource {
        BATCH, BO_HISTORY
    }

    private static class Disabled extends RuntimeException {}

    public List<Target> targets(LocalDate roster, LocalDate through) {
        return dao.missing(roster, through);
    }

    public List<Target> historyTargets(LocalDate roster, LocalDate through, String ticker) {
        return dao.historyTargets(roster, through, ticker);
    }

    public String collect(long run, LocalDate through, List<Target> targets, boolean manual) {
        return collect(run, targets, target -> dao.save(run, load(target, through, manual)));
    }

    public String collectHistory(long run, LocalDate through, Target target) {
        return collect(run, List.of(target), item -> dao.saveHistory(run, history(item.symbol(), through)));
    }

    @FunctionalInterface
    private interface CollectTarget {
        void collect(Target target) throws InterruptedException;
    }

    private String collect(long run, List<Target> targets, CollectTarget action) {
        String status = "SUCCESS";
        for (Target target : targets) {
            try {
                action.collect(target);
            } catch (Disabled disabled) {
                status = "INTERRUPTED";
                break;
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                status = "INTERRUPTED";
                break;
            } catch (RuntimeException ex) {
                status = "PARTIAL_FAILED";
                Throwable cause = ex.getCause() == null ? ex : ex.getCause();
                int code = cause instanceof RestClientResponseException response
                        ? response.getStatusCode().value() : 0;
                dao.fail(run, target.symbol(), code == 0 ? cause.getClass().getSimpleName() : "HTTP " + code);
                log.warn("대표주 일봉 실패 symbol={} status={} type={}", target.symbol(), code,
                        cause.getClass().getSimpleName());
                if (code == 429 || code == 401 || code == 403) {
                    status = code == 429 ? "RATE_LIMITED" : "AUTH_FAILED";
                    break;
                }
            }
        }
        return status;
    }

    private int manualCount(LocalDate last, LocalDate through) {
        return last == null ? MAX_BARS : (int) Math.min(MAX_BARS, ChronoUnit.DAYS.between(last, through));
    }

    List<EtfClosingPriceLookupResult> load(Target target, LocalDate through, boolean manual) throws InterruptedException {
        LocalDate last = target.lastDate();
        if (last != null && !last.isBefore(through)) return List.of();
        int count = manual ? manualCount(last, through) : 1;
        List<EtfClosingPriceLookupResult> page = requestPage(target.symbol(), through, count, RequestSource.BATCH);
        requireClose(page, through);
        return page.stream().filter(bar -> last == null || bar.tradeDate().isAfter(last)).toList();
    }

    private List<EtfClosingPriceLookupResult> history(String symbol, LocalDate through) throws InterruptedException {
        LocalDate start = through.minusYears(2);
        LocalDate cursor = through;
        List<EtfClosingPriceLookupResult> rows = new ArrayList<>();
        while (!cursor.isBefore(start)) {
            List<EtfClosingPriceLookupResult> page = requestPage(symbol, cursor, MAX_BARS, RequestSource.BO_HISTORY);
            if (cursor.equals(through)) requireClose(page, through);
            for (EtfClosingPriceLookupResult bar : page) {
                if (!bar.tradeDate().isBefore(start)) rows.add(bar);
            }
            if (page.size() < MAX_BARS) break;
            // 다음 조회 기준일은 직전 페이지의 가장 오래된 거래일 바로 전날이다.
            cursor = page.getFirst().tradeDate().minusDays(1);
        }
        return rows;
    }

    private void requireClose(List<EtfClosingPriceLookupResult> page, LocalDate through) {
        if (page.isEmpty() || !page.getLast().tradeDate().equals(through)) {
            throw new IllegalStateException("마감 일봉 미제공");
        }
    }

    private List<EtfClosingPriceLookupResult> requestPage(String symbol, LocalDate through, int count, RequestSource source)
            throws InterruptedException {
        Duration delay = Duration.ofSeconds(source == RequestSource.BO_HISTORY ? 30 : 5);
        List<EtfClosingPriceLookupResult> page = pacer.request(delay, () -> {
            if (source == RequestSource.BATCH && !jobs.enabled(BatchJobDao.WATCH)) throw new Disabled();
            return prices.findRecentDailyClosingPrices("TOSSINVEST", symbol, through, count);
        });
        if (page.size() > count) throw new IllegalStateException("요청 일봉 수 초과");
        LocalDate previous = null;
        for (EtfClosingPriceLookupResult bar : page) {
            LocalDate date = bar.tradeDate();
            if (!symbol.equals(bar.providerSymbol()) || date.isAfter(through)
                    || (previous != null && !date.isAfter(previous))) {
                throw new IllegalStateException("일봉 종목 또는 날짜 불일치");
            }
            previous = date;
        }
        return page;
    }
}
