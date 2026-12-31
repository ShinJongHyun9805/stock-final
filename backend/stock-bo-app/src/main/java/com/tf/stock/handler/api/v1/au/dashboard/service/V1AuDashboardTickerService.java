package com.tf.stock.handler.api.v1.au.dashboard.service;

import com.tf.stock.common.exception.InvalidResourceException;
import com.tf.stock.common.external.dashboard.StockTickerCatalogPort;
import com.tf.stock.dao.data_source_default.StockTickerDao;
import com.tf.stock.dao.data_source_default.model.entity.catalog.StockTicker;
import com.tf.stock.handler.api.v1.au.dashboard.dto.ResDashboardGetStockSearch;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class V1AuDashboardTickerService {

    private final StockTickerDao repository;
    private final StockTickerCatalogPort catalog;
    private Instant nextAttempt = Instant.MIN;

    @EventListener(ApplicationReadyEvent.class)
    public void initialize() {
        if (!catalog.isConfigured()) return;

        try {
            ensureLoaded();
        } catch (StockTickerCatalogPort.LookupException exception) {
            log.warn("Stock ticker import failed: {}", exception.getMessage());
        }
    }

    public List<ResDashboardGetStockSearch> getStockSearch(final String query) {
        String input = query.strip();
        if (input.isEmpty() || input.length() > 255) {
            throw new InvalidResourceException("종목명, 종목 코드 또는 티커를 입력해 주세요.");
        }
        ensureLoaded();

        Optional<StockTicker> ticker = repository.findBySymbol(input.toUpperCase(Locale.ROOT));
        if (ticker.isPresent()) return List.of(ResDashboardGetStockSearch.from(ticker.get()));

        List<StockTicker> matches = repository.findByName(input);
        if (matches.isEmpty() && input.length() >= 2) matches = repository.findByNameStartingWith(input);
        return matches.stream().map(ResDashboardGetStockSearch::from).toList();
    }

    public Optional<String> findDisplayName(final String symbol) {
        return repository.findBySymbol(symbol).map(StockTicker::displayName);
    }

    private synchronized void ensureLoaded() {
        if (repository.hasTickers()) return;

        if (!catalog.isConfigured() || Instant.now().isBefore(nextAttempt)) {
            throw new StockTickerCatalogPort.LookupException("Stock ticker catalog is unavailable");
        }
        try {
            List<StockTicker> tickers = catalog.download();
            if (tickers.isEmpty()) {
                throw new StockTickerCatalogPort.LookupException("Toss Invest returned an empty stock catalog");
            }
            repository.insertAll(tickers);
            log.info("Imported {} stock tickers", tickers.size());
        } catch (StockTickerCatalogPort.LookupException exception) {
            nextAttempt = Instant.now().plusSeconds(15);
            throw exception;
        }
    }
}
