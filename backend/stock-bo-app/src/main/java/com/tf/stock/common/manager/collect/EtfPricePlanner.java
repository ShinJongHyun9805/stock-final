package com.tf.stock.common.manager.collect;

import com.tf.stock.common.exception.InvalidResourceException;
import com.tf.stock.common.external.etf.EtfClosingPriceLookupException;
import com.tf.stock.common.external.etf.EtfClosingPriceLookupPort;
import com.tf.stock.common.external.etf.EtfClosingPriceLookupResult;
import com.tf.stock.common.external.market.UsMarketCalendarLookupPort;
import com.tf.stock.common.external.market.UsMarketSession;
import com.tf.stock.dao.data_source_default.EtfPriceDao;
import com.tf.stock.dao.data_source_default.model.entity.etf.Etf;
import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.TreeSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class EtfPricePlanner {
    private static final int HISTORY_SESSIONS = 200;
    private final UsMarketCalendarLookupPort calendar;
    private final EtfPriceDao prices;
    private final EtfClosingPriceLookupPort referencePrices;

    public record Range(Etf etf, LocalDate end, int count) {}
    // 최근 거래일과 과거 보완 대상 날짜를 합친다. 전체 재수집이면 날짜 목록은 비어 있다.
    public record Plan(List<LocalDate> dates, List<Range> ranges) {}

    public Plan plan(List<Etf> etfs, LocalDate through, int count, boolean full) {
        if (count < 1 || count > 200) throw new InvalidResourceException("Invalid candle count");
        if (full) {
            return new Plan(List.of(), etfs.stream().map(e -> new Range(e, through, count)).toList());
        }
        // 주말과 휴장일을 포함해 넉넉히 읽되, 실제 수집 범위는 정확히 count 거래일로 제한한다.
        LocalDate since = through.minusDays(2L * count + 7);
        var rows = prices.findStoredDates(since, through);
        List<LocalDate> dates = tradingDates(through, count, rows);
        if (dates.get(1).isBefore(since)) rows = prices.findStoredDates(dates.get(1), through);
        Map<Long, Set<LocalDate>> stored = new HashMap<>();
        for (var price : rows) {
            stored.computeIfAbsent(price.etfId(), key -> new HashSet<>()).add(price.tradeDate());
        }
        // 신규 거래일도 200일에 포함한다. 보완이 끝난 날도 세어 오래된 누락분이
        // 다음 실행 때 다시 수집 범위로 들어오지 않도록 한다.
        var history = prices.findRecentTradeDates(dates.getFirst(), HISTORY_SESSIONS - count);
        LocalDate repairStart = history.isEmpty() ? dates.get(1) : history.getFirst();
        var timeline = new TreeSet<>(dates);
        Map<Long, Map<LocalDate, LocalDate>> incomplete = new HashMap<>();
        for (var row : prices.findIncompleteDates(repairStart, dates.getLast())) {
            timeline.add(row.tradeDate());
            incomplete.computeIfAbsent(row.etfId(), key -> new HashMap<>())
                    .put(row.tradeDate(), row.previousTradeDate());
        }
        var allDates = List.copyOf(timeline);
        List<Range> ranges = new ArrayList<>();
        for (Etf etf : etfs) {
            Set<LocalDate> present = stored.getOrDefault(etf.getId(), Set.of());
            var repairs = incomplete.getOrDefault(etf.getId(), Map.of());
            int missing = 0;
            LocalDate last = null;
            for (LocalDate date : allDates) {
                boolean recent = !date.isBefore(dates.get(1));
                boolean needed = repairs.containsKey(date) || (recent && !present.contains(date));
                // 과거의 불연속 누락은 날짜 목록에서 이웃해도 별도 요청으로 분리한다.
                if (missing > 0 && (!needed || missing == 200 || (!recent && !last.equals(repairs.get(date))))) {
                    ranges.add(new Range(etf, last, missing));
                    missing = 0;
                }
                if (needed) missing++;
                last = date;
            }
            if (missing > 0) ranges.add(new Range(etf, last, missing));
        }
        return new Plan(allDates, List.copyOf(ranges));
    }

    private List<LocalDate> tradingDates(LocalDate through, int count, List<EtfPriceDao.StoredDate> rows) {
        // 다른 ETF가 보유한 전 거래일 링크도 공유한다. 단순히 DB 날짜를 나열하면
        // 모든 종목에서 동시에 누락된 거래일을 휴장일로 오인하게 된다.
        Map<LocalDate, Set<LocalDate>> links = new HashMap<>();
        var known = new TreeSet<LocalDate>();
        for (var row : rows) {
            LocalDate date = row.tradeDate();
            known.add(date);
            LocalDate prev = row.previousTradeDate();
            if (prev != null && prev.isBefore(date)) {
                links.computeIfAbsent(date, key -> new HashSet<>()).add(prev);
                known.add(prev);
            }
        }

        Deque<LocalDate> dates = new ArrayDeque<>();
        LocalDate cursor = through;
        while (dates.size() < count) {
            Set<LocalDate> candidates = links.getOrDefault(cursor, Set.of());
            LocalDate previous = known.lower(cursor);
            if (candidates.size() == 1 && previous != null && candidates.contains(previous)) {
                dates.addFirst(cursor);
                cursor = previous;
                continue;
            }
            LocalDate limit = cursor;
            List<LocalDate> sessions = calendar.findSessions(limit).stream()
                    .filter(s -> s.regularMarketEndAt() != null)
                    .map(UsMarketSession::marketDate)
                    .filter(d -> !d.isAfter(limit)).distinct().sorted().toList();
            if (sessions.size() == 2 && sessions.getLast().equals(limit)) {
                dates.addFirst(limit);
                cursor = sessions.getFirst();
            } else if (dates.isEmpty() && !known.contains(limit) && sessions.size() == 1
                    && sessions.getFirst().isBefore(limit)) {
                // 명시적으로 휴장일을 요청한 경우에만 기준일을 직전 거래일로 조정한다.
                cursor = sessions.getFirst();
            } else {
                // 이미 확인된 거래일을 건너뛰지 않는다. 캘린더가 비면 남은 구간을 일봉으로 확인한다.
                int size = Math.min(count - dates.size() + 1, 200);
                var history = referenceDates(limit, size);
                for (int i = history.size() - 1; i > 0; i--) dates.addFirst(history.get(i));
                cursor = history.getFirst();
            }
        }
        dates.addFirst(cursor);
        return List.copyOf(dates);
    }

    private List<LocalDate> referenceDates(LocalDate end, int size) {
        log.warn("미국 캘린더 응답 불완전, SPY 일봉 거래일 확인. end={}, count={}", end, size);
        try {
            var dates = referencePrices.findRecentDailyClosingPrices("TOSSINVEST", "SPY", end, size).stream()
                    .map(EtfClosingPriceLookupResult::tradeDate)
                    .filter(d -> d != null && !d.isAfter(end)).distinct().sorted().toList();
            if (dates.size() == size && end.equals(dates.getLast())) return dates;
        } catch (EtfClosingPriceLookupException ex) {
            log.warn("SPY 거래일 조회 실패. end={}, error={}", end, ex.getClass().getSimpleName());
        }
        throw new InvalidResourceException("미국 거래일을 확인할 수 없습니다. 잠시 후 다시 시도해 주세요. (" + end + ")");
    }
}
