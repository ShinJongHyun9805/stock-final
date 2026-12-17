package com.tf.stock.common.manager.collect;

import com.tf.stock.common.exception.InvalidResourceException;
import com.tf.stock.common.external.etf.EtfClosingPriceLookupException;
import com.tf.stock.common.external.etf.EtfClosingPriceLookupPort;
import com.tf.stock.common.external.etf.EtfClosingPriceLookupResult;
import com.tf.stock.dao.data_source_default.EtfCategoryDao;
import com.tf.stock.dao.data_source_default.EtfDao;
import com.tf.stock.dao.data_source_default.EtfPriceDao;
import com.tf.stock.dao.data_source_default.model.entity.etf.Etf;
import com.tf.stock.dao.data_source_default.model.entity.etf.EtfPrice;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service
public class EtfHistoryService {
    private static final Set<String> EXCLUDED = Set.of("SOXX", "SPY");
    // IBIT began trading on Nasdaq on 2024-01-11.
    private static final Map<String, LocalDate> FIRST_SESSION = Map.of("IBIT", LocalDate.of(2024, 1, 11));
    private final EtfDao etfs;
    private final EtfCategoryDao categories;
    private final EtfPriceDao prices;
    private final EtfClosingPriceLookupPort lookup;
    private final EtfPriceSaveService saver;
    private final Executor executor;
    private final HistoryPacer pacer;
    private volatile Progress progress = new Progress("IDLE", 0, 0, null, 0, 0, 0, List.of());

    public record Progress(String status, int completed, int total, String ticker, int requests,
                           int inserted, int repaired, List<String> errors) {}

    public EtfHistoryService(EtfDao etfs, EtfCategoryDao categories, EtfPriceDao prices,
            EtfClosingPriceLookupPort lookup, EtfPriceSaveService saver, HistoryPacer pacer,
            @Qualifier("etfPriceCollectionExecutor") Executor executor) {
        this.etfs = etfs;
        this.categories = categories;
        this.prices = prices;
        this.lookup = lookup;
        this.saver = saver;
        this.pacer = pacer;
        this.executor = executor;
    }

    public Progress status() {
        return progress;
    }

    public synchronized Progress start() {
        if ("RUNNING".equals(progress.status())) return progress;
        var active = categories.findAllActiveOrderByDisplayOrder().stream().map(c -> c.getId()).collect(Collectors.toSet());
        var targets = etfs.findAllActiveOrderByCategoryAndDisplayOrder().stream()
                .filter(e -> active.contains(e.getCategoryId()) && !EXCLUDED.contains(e.getTicker()))
                .filter(e -> "TOSSINVEST".equals(e.getProvider()) && e.getTicker().equals(e.getProviderSymbol()))
                .toList();
        if (targets.isEmpty()) throw new InvalidResourceException("과거 일봉 수집 대상이 없습니다.");
        var dates = referenceDates();
        progress = new Progress("RUNNING", 0, targets.size(), targets.getFirst().getTicker(), 0, 0, 0, List.of());
        try {
            executor.execute(() -> run(targets, dates));
        } catch (RuntimeException e) {
            progress = new Progress("FAILED", 0, targets.size(), null, 0, 0, 0, List.of("수집 작업 시작 실패"));
            throw e;
        }
        return progress;
    }

    // SOXX는 저장된 거래일만 읽는다. 첫 날짜는 직전 거래일 연결용이다.
    private List<LocalDate> referenceDates() {
        var through = prices.findLatestTradeDate().orElseThrow(() -> new InvalidResourceException("일봉 데이터가 없습니다."));
        var since = through.minusYears(3).plusDays(1);
        var soxx = etfs.findByTicker("SOXX").orElseThrow(() -> new InvalidResourceException("SOXX 설정을 확인해 주세요."));
        var rows = prices.findByEtfIdAndTradeDateBetween(soxx.getId(), since, through).stream()
                .sorted(Comparator.comparing(EtfPrice::getTradeDate)).toList();
        if (rows.size() < 700 || !through.equals(rows.getLast().getTradeDate())
                || rows.getFirst().getPreviousTradeDate() == null || !rows.getFirst().getPreviousTradeDate().isBefore(since)) {
            throw new InvalidResourceException("SOXX 기준 거래일이 부족합니다. 최신 일봉을 확인해 주세요.");
        }
        var dates = new ArrayList<LocalDate>();
        dates.add(rows.getFirst().getPreviousTradeDate());
        for (var row : rows) {
            if (!dates.getLast().equals(row.getPreviousTradeDate())) throw new InvalidResourceException("SOXX 거래일 연결 오류");
            dates.add(row.getTradeDate());
        }
        return dates;
    }

    private void run(List<Etf> targets, List<LocalDate> dates) {
        var errors = new ArrayList<String>();
        int done = 0, requests = 0, inserted = 0, repaired = 0;
        String ticker = null;
        try {
            for (var etf : targets) {
                ticker = etf.getTicker();
                progress = new Progress("RUNNING", done, targets.size(), ticker, requests, inserted, repaired, List.copyOf(errors));
                try {
                    var stored = prices.findByEtfIdAndTradeDateBetween(etf.getId(), dates.get(1), dates.getLast())
                            .stream().collect(Collectors.toMap(EtfPrice::getTradeDate, Function.identity()));
                    LocalDate first = FIRST_SESSION.getOrDefault(ticker, dates.get(1));
                    int end = dates.size() - 1;
                    while (end > 0 && !dates.get(end).isBefore(first)) {
                        if (complete(stored.get(dates.get(end)), dates.get(end - 1))) {
                            end--;
                            continue;
                        }
                        int start = end;
                        while (start > 1 && end - start + 1 < 200 && !dates.get(start - 1).isBefore(first)
                                && !complete(stored.get(dates.get(start - 1)), dates.get(start - 2))) start--;
                        pacer.awaitNext();
                        requests++;
                        List<EtfClosingPriceLookupResult> page;
                        try {
                            page = lookup.findRecentDailyClosingPrices("TOSSINVEST", etf.getProviderSymbol(),
                                    dates.get(end), end - start + 1);
                        } finally {
                            pacer.afterResponse();
                        }
                        if (page.size() != end - start + 1 || page.stream().anyMatch(p ->
                                !etf.getProviderSymbol().equals(p.providerSymbol()) || p.volume() == null || p.volume() <= 0)) {
                            throw new InvalidResourceException("일봉 응답 누락 · " + dates.get(end));
                        }
                        var result = saver.saveHistoryPage(etf, page, dates.subList(start - 1, end + 1));
                        inserted += result.savedCount();
                        repaired += result.updatedCount();
                        progress = new Progress("RUNNING", done, targets.size(), ticker, requests, inserted, repaired, List.copyOf(errors));
                        end = start - 1;
                    }
                } catch (InvalidResourceException e) {
                    errors.add(ticker + " · " + e.getMessage());
                }
                done++;
            }
            progress = new Progress(errors.isEmpty() ? "SUCCESS" : "PARTIAL_FAILED", done, targets.size(),
                    null, requests, inserted, repaired, List.copyOf(errors));
        } catch (Exception e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            boolean limited = e instanceof EtfClosingPriceLookupException && String.valueOf(e.getMessage()).contains("429");
            errors.add(ticker + (limited ? " · 토스 호출 한도 초과로 중단" : " · 수집 중단. 저장된 구간은 유지됩니다."));
            progress = new Progress("FAILED", done, targets.size(), ticker, requests, inserted, repaired, List.copyOf(errors));
        }
    }

    private static boolean complete(EtfPrice row, LocalDate previous) {
        return row != null && previous.equals(row.getPreviousTradeDate()) && row.getOpenPrice() != null
                && row.getHighPrice() != null && row.getLowPrice() != null && row.getClosePrice() != null
                && row.getVolume() != null && row.getVolume() > 0 && row.getLowPrice().signum() > 0
                && row.getHighPrice().compareTo(row.getOpenPrice().max(row.getClosePrice())) >= 0
                && row.getLowPrice().compareTo(row.getOpenPrice().min(row.getClosePrice())) <= 0;
    }
}
