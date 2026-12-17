package com.tf.stock.handler.api.v1.au.barometer.service;

import com.tf.stock.handler.api.v1.au.barometer.dto.ResSpyClose;
import com.tf.stock.handler.api.v1.au.barometer.dto.ResEtfStock;
import com.tf.stock.common.exception.NotFoundException;
import com.tf.stock.common.external.etf.EtfClosingPriceLookupPort;
import org.springframework.transaction.annotation.Propagation;
import com.tf.stock.handler.api.v1.au.barometer.dto.ResEtfHistory;
import com.tf.stock.dao.data_source_default.EtfCategoryDao;
import com.tf.stock.dao.data_source_default.EtfDao;
import com.tf.stock.dao.data_source_default.EtfPriceDao;
import com.tf.stock.dao.data_source_default.model.entity.etf.Etf;
import com.tf.stock.dao.data_source_default.model.entity.etf.EtfCategory;
import com.tf.stock.dao.data_source_default.model.entity.etf.EtfPrice;
import com.tf.stock.handler.api.v1.au.barometer.dto.BarometerGroup;
import com.tf.stock.handler.api.v1.au.barometer.dto.BarometerItem;
import com.tf.stock.handler.api.v1.au.barometer.dto.BarometerPeriod;
import com.tf.stock.handler.api.v1.au.barometer.dto.BarometerViewGroup;
import com.tf.stock.handler.api.v1.au.barometer.dto.BarometerViewItem;
import com.tf.stock.handler.api.v1.au.barometer.dto.DailyChange;
import com.tf.stock.handler.api.v1.au.barometer.dto.ResBarometerEtfsGetIndex;
import com.tf.stock.handler.api.v1.au.barometer.dto.ResBarometerEtfsGetPeriodsPath;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class V1AuBarometerEtfsService {

    private static final int WEEKLY_SESSIONS = 5;

    private final EtfDao etfDao;
    private final EtfCategoryDao etfCategoryDao;
    private final EtfPriceDao etfPriceDao;
    private final EtfClosingPriceLookupPort benchmarkPrices;

    // 장 마감 직후에도 대시보드의 현지 전날 대신 이미 수집된 ETF 기준일에 맞춘다.
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public List<ResSpyClose> getSpy(LocalDate asOf) {
        LocalDate through = effectiveTradeDate(asOf);
        // 200봉 분석이 가능한 날짜마다 직전 20거래일과 비교하되 토스 요청은 한 번으로 제한한다.
        int historySize = etfPriceDao.findRecentTradeDates(through, 400).size();
        if (historySize < 200) return List.of();
        int count = Math.min(200, historySize - 200 + 21);
        return benchmarkPrices.findRecentDailyClosingPrices("TOSSINVEST", "SPY", through, count).stream()
                .map(p -> new ResSpyClose(p.tradeDate(), p.closePrice())).toList();
    }

    /**
     * 저장된 ETF 가격 데이터의 최신 거래일 기준 ETF 바로미터 데이터를 조회한다.
     */
    public ResBarometerEtfsGetIndex getIndex() {

        List<Etf> etfs = etfDao.findAllActiveOrderByCategoryAndDisplayOrder();
        if (etfs.isEmpty()) {
            throw new NotFoundException("Active ETF not found");
        }

        LocalDate tradeDate = latestTradeDate();

        List<EtfCategory> categories = etfCategoryDao.findAllActiveOrderByDisplayOrder();

        List<EtfPrice> prices = etfPriceDao.findAllByTradeDate(tradeDate);
        if (prices.isEmpty()) {
            throw new NotFoundException("ETF price data not found. tradeDate=" + tradeDate);
        }

        Map<Long, EtfPrice> pricesByEtfId = prices.stream()
                .collect(Collectors.toMap(EtfPrice::getEtfId, Function.identity()));
        Map<Long, List<Etf>> etfsByCategoryId = etfs.stream()
                .collect(Collectors.groupingBy(Etf::getCategoryId));

        List<BarometerGroup> groups = categories.stream()
                .map(category -> toGroupResponse(category, etfsByCategoryId.getOrDefault(category.getId(), List.of()), pricesByEtfId))
                .toList();

        return new ResBarometerEtfsGetIndex(tradeDate, groups);
    }

    /**
     * 화면 탭에서 사용하는 기간별 ETF 바로미터 데이터를 조회한다.
     */
    public ResBarometerEtfsGetPeriodsPath getPeriodsPath(final BarometerPeriod period) {
        return getPeriodsPath(period, null);
    }

    public ResBarometerEtfsGetPeriodsPath getPeriodsPath(BarometerPeriod period, LocalDate asOf) {
        int window = period == BarometerPeriod.WEEKLY ? WEEKLY_SESSIONS : 1;
        LocalDate end = effectiveTradeDate(asOf);
        List<LocalDate> dates = etfPriceDao.findRecentTradeDates(end, window * 2);
        if (dates.size() < window * 2) {
            throw new NotFoundException("비교하려면 " + window * 2 + "거래일의 종가가 필요합니다.");
        }
        Map<Long, List<EtfPrice>> prices = etfPriceDao.findAllByTradeDateBetween(dates.getFirst(), end).stream()
                .sorted(Comparator.comparing(EtfPrice::getTradeDate))
                .collect(Collectors.groupingBy(EtfPrice::getEtfId));
        Map<Long, List<Etf>> byCategory = groupEtfsByCategory(findActiveEtfs());
        List<BarometerViewGroup> groups = etfCategoryDao.findAllActiveOrderByDisplayOrder().stream()
                .map(category -> {
                    List<BarometerViewItem> items = byCategory.getOrDefault(category.getId(), List.of()).stream()
                            .map(etf -> comparisonItem(etf, prices.getOrDefault(etf.getId(), List.of()), window))
                            .toList();
                    return new BarometerViewGroup(category.getId(), category.getName(), category.getItemLabel(), items);
                }).toList();
        return new ResBarometerEtfsGetPeriodsPath(period.name(), end, dates.getFirst(), end, dates, groups);
    }

    /**
     * 카테고리와 ETF 목록을 바로미터 그룹 응답으로 변환한다.
     */
    private BarometerGroup toGroupResponse(
            final EtfCategory category,
            final List<Etf> etfs,
            final Map<Long, EtfPrice> pricesByEtfId
    ) {
        List<BarometerItem> items = etfs.stream()
                .map(etf -> toItemResponse(etf, pricesByEtfId.get(etf.getId())))
                .toList();
        return new BarometerGroup(
                category.getId(),
                category.getName(),
                category.getItemLabel(),
                items
        );
    }

    /**
     * ETF와 가격 데이터를 바로미터 개별 항목 응답으로 변환한다.
     */
    private BarometerItem toItemResponse(final Etf etf, final EtfPrice price) {
        if (price == null) {
            return new BarometerItem(etf.getId(), etf.getTicker(), etf.getName(), null, null, null);
        }
        return new BarometerItem(
                etf.getId(),
                etf.getTicker(),
                etf.getName(),
                price.getClosePrice(),
                price.getVolume(),
                calculateTradingValue(price)
        );
    }

    private BarometerViewItem comparisonItem(Etf etf, List<EtfPrice> prices, int window) {
        if (prices.size() != window * 2 || !isContinuous(prices)) {
            return new BarometerViewItem(etf.getId(), etf.getTicker(), etf.getName(),
                    null, null, null, null, null, null, null, "MISSING", "연속 거래일 자료 부족", List.of());
        }

        List<EtfPrice> prior = prices.subList(0, window);
        List<EtfPrice> recent = prices.subList(window, window * 2);
        BigDecimal base = average(prior, EtfPrice::getClosePrice);
        BigDecimal price = average(recent, EtfPrice::getClosePrice);
        BigDecimal change = price.subtract(base);
        BigDecimal rate = change.movePointRight(2).divide(base, 8, RoundingMode.HALF_UP);
        List<DailyChange> daily = window == 1 ? List.of(
                new DailyChange(prices.getFirst().getTradeDate(), base, null),
                new DailyChange(prices.getLast().getTradeDate(), price, rate)) : List.of();
        return new BarometerViewItem(etf.getId(), etf.getTicker(), etf.getName(), price, base, change, rate,
                recent.stream().mapToLong(EtfPrice::getVolume).sum(),
                average(recent, this::calculateTradingValue), average(prior, this::calculateTradingValue),
                "READY", null, daily);
    }

    private BigDecimal average(List<EtfPrice> prices, Function<EtfPrice, BigDecimal> value) {
        return prices.stream().map(value).reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(prices.size()));
    }

    private boolean isContinuous(List<EtfPrice> prices) {
        LocalDate previous = null;
        for (EtfPrice price : prices) {
            if (price.getClosePrice().signum() <= 0 || price.getVolume() < 0) return false;
            if (previous != null) {
                LocalDate expected = price.getPreviousTradeDate();
                // 연결 정보가 없는 과거 데이터는 인접한 평일만 인정한다.
                if (expected == null) {
                    expected = price.getTradeDate().minusDays(1);
                    while (expected.getDayOfWeek() == DayOfWeek.SATURDAY || expected.getDayOfWeek() == DayOfWeek.SUNDAY) {
                        expected = expected.minusDays(1);
                    }
                }
                if (!previous.equals(expected)) return false;
            }
            previous = price.getTradeDate();
        }
        return true;
    }

    private List<Etf> findActiveEtfs() {
        List<Etf> etfs = etfDao.findAllActiveOrderByCategoryAndDisplayOrder();
        if (etfs.isEmpty()) {
            throw new NotFoundException("Active ETF not found");
        }
        return etfs;
    }

    private LocalDate effectiveTradeDate(LocalDate asOf) {
        if (asOf == null) return latestTradeDate();
        return etfPriceDao.findRecentTradeDates(asOf, 1).stream().findFirst()
                .orElseThrow(() -> new NotFoundException("선택한 기준일까지 저장된 ETF 종가가 없습니다."));
    }

    public ResEtfHistory getHistory(LocalDate asOf) {
        LocalDate through = effectiveTradeDate(asOf);
        List<LocalDate> dates = etfPriceDao.findRecentTradeDates(through, 400);
        var prices = etfPriceDao.findAllByTradeDateBetween(dates.getFirst(), through).stream()
                .sorted(Comparator.comparing(EtfPrice::getTradeDate))
                .collect(Collectors.groupingBy(EtfPrice::getEtfId, Collectors.mapping(p ->
                        new ResEtfHistory.Bar(p.getTradeDate(), p.getPreviousTradeDate(), p.getOpenPrice(),
                                p.getHighPrice(), p.getLowPrice(), p.getClosePrice(), p.getVolume()), Collectors.toList())));
        var categories = etfCategoryDao.findAllActiveOrderByDisplayOrder().stream().map(EtfCategory::getId).collect(Collectors.toSet());
        var series = findActiveEtfs().stream().filter(etf -> categories.contains(etf.getCategoryId()))
                .map(etf -> new ResEtfHistory.Series(etf.getTicker(), prices.getOrDefault(etf.getId(), List.of()))).toList();
        return new ResEtfHistory(dates, series);
    }

    private LocalDate latestTradeDate() {
        return etfPriceDao.findLatestTradeDate()
                .orElseThrow(() -> new NotFoundException("ETF price data not found"));
    }

    private Map<Long, List<Etf>> groupEtfsByCategory(final List<Etf> etfs) {
        return etfs.stream()
                .collect(Collectors.groupingBy(Etf::getCategoryId));
    }

    /**
     * 종가와 거래량으로 거래대금을 계산한다.
     */
    private BigDecimal calculateTradingValue(final EtfPrice price) {
        return price.getClosePrice().multiply(BigDecimal.valueOf(price.getVolume()));
    }

    public List<ResEtfStock> getStocks(Long etfId) {
        etfDao.findByIdAndActiveTrue(etfId)
                .orElseThrow(() -> new NotFoundException("활성 ETF를 찾을 수 없습니다."));
        return etfDao.findStocks(etfId).stream()
                .map(stock -> new ResEtfStock(stock.getSymbol(), stock.getName(), stock.getWeight(), stock.getAsOfDate()))
                .toList();
    }
}
