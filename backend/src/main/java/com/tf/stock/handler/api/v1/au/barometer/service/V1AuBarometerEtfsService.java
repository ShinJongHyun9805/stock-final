package com.tf.stock.handler.api.v1.au.barometer.service;

import com.tf.stock.common.exception.NotFoundException;
import com.tf.stock.dao.data_source_default.EtfCategoryDao;
import com.tf.stock.dao.data_source_default.EtfDao;
import com.tf.stock.dao.data_source_default.EtfPriceDao;
import com.tf.stock.dao.data_source_default.EtfRealtimeSnapshotDao;
import com.tf.stock.dao.data_source_default.EtfRealtimeSnapshotItemDao;
import com.tf.stock.dao.data_source_default.model.entity.etf.Etf;
import com.tf.stock.dao.data_source_default.model.entity.etf.EtfCategory;
import com.tf.stock.dao.data_source_default.model.entity.etf.EtfPrice;
import com.tf.stock.dao.data_source_default.model.entity.realtime.EtfRealtimeSnapshot;
import com.tf.stock.dao.data_source_default.model.entity.realtime.EtfRealtimeSnapshotItem;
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
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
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

    private static final int DAILY_DATE_COLUMN_COUNT = 7;

    private final EtfDao etfDao;
    private final EtfCategoryDao etfCategoryDao;
    private final EtfPriceDao etfPriceDao;
    private final EtfRealtimeSnapshotDao etfRealtimeSnapshotDao;
    private final EtfRealtimeSnapshotItemDao etfRealtimeSnapshotItemDao;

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
        return switch (period) {
            case REALTIME -> findRealtimeBarometer();
            case DAILY -> findDailyBarometer();
            case WEEKLY -> findWeeklyBarometer();
        };
    }

    private ResBarometerEtfsGetPeriodsPath findRealtimeBarometer() {

        // 활성화 된 ETF 조회
        List<Etf> etfs = findActiveEtfs();

        // 활성화 된 ETF 카테고리 조회
        List<EtfCategory> categories = etfCategoryDao.findAllActiveOrderByDisplayOrder();

        // 활성화 된 ETF 카테고리에 속한 ETF 조회
        Map<Long, List<Etf>> etfsByCategoryId = groupEtfsByCategory(etfs);

        // 최신 실시간 스냅샷을 조회한다. 수집 전이면 빈 상태로 응답한다.
        EtfRealtimeSnapshot snapshot = etfRealtimeSnapshotDao.findLatest().orElse(null);

        // 스냅샷 항목을 ETF ID 기준으로 매핑해 각 ETF 응답 생성 시 사용한다.
        Map<Long, EtfRealtimeSnapshotItem> itemsByEtfId = snapshot == null ?
                Map.of()
                : etfRealtimeSnapshotItemDao.findAllBySnapshotId(snapshot.getId())
                        .stream()
                        .collect(Collectors.toMap(EtfRealtimeSnapshotItem::getEtfId, Function.identity()));

        // 최신 스냅샷 직전 회차를 조회해 "이전 수집 대비" 등락률 계산 기준으로 사용한다.
        EtfRealtimeSnapshot previousSnapshot = snapshot == null
                ? null
                : etfRealtimeSnapshotDao.findPrevious(snapshot.getId()).orElse(null);

        // 직전 스냅샷 항목도 ETF ID 기준으로 매핑한다. 직전 수집이 없으면 등락률은 null로 내려간다.
        Map<Long, EtfRealtimeSnapshotItem> previousItemsByEtfId = previousSnapshot == null ?
                Map.of()
                : etfRealtimeSnapshotItemDao.findAllBySnapshotId(previousSnapshot.getId())
                        .stream()
                        .collect(Collectors.toMap(EtfRealtimeSnapshotItem::getEtfId, Function.identity()));

        // 카테고리 표시 순서에 맞춰 실시간 바로미터 그룹 응답을 생성한다.
        List<BarometerViewGroup> groups = categories.stream()
                .map(category -> toRealtimeGroupResponse(
                        category,
                        etfsByCategoryId.getOrDefault(category.getId(), List.of()),
                        itemsByEtfId,
                        previousItemsByEtfId
                ))
                .toList();

        // 실시간 응답은 거래일 구간 대신 스냅샷 생성 시각을 내려준다.
        return new ResBarometerEtfsGetPeriodsPath(
                BarometerPeriod.REALTIME.name(),
                null,
                null,
                null,
                snapshot == null ? null : snapshot.getSnapshotAt(),
                List.of(),
                groups
        );
    }

    private ResBarometerEtfsGetPeriodsPath findDailyBarometer() {
        // 화면 컬럼으로 사용할 최근 저장 거래일 목록을 오래된 날짜부터 가져온다.
        List<LocalDate> tradeDates = recentTradeDates();

        // 일별 매트릭스 조회 범위는 최근 거래일 목록의 첫 날짜부터 마지막 날짜까지다.
        LocalDate startDate = tradeDates.getFirst();
        LocalDate tradeDate = tradeDates.getLast();

        // 화면에는 현재 활성 ETF/카테고리만 보여준다.
        List<Etf> etfs = findActiveEtfs();
        List<EtfCategory> categories = etfCategoryDao.findAllActiveOrderByDisplayOrder();

        // 최근 거래일 목록을 포함하는 날짜 범위의 가격 데이터를 한 번에 조회한다.
        List<EtfPrice> prices = etfPriceDao.findAllByTradeDateBetween(startDate, tradeDate);
        if (prices.isEmpty()) {
            throw new NotFoundException("ETF price data not found. tradeDate=" + tradeDate);
        }

        // ETF별, 거래일별 가격을 빠르게 찾기 위해 2단 Map으로 변환한다.
        Map<Long, Map<LocalDate, EtfPrice>> pricesByEtfId = prices.stream()
                // 범위 조회에 포함됐지만 최근 거래일 컬럼에 없는 날짜는 화면 계산에서 제외한다.
                .filter(price -> tradeDates.contains(price.getTradeDate()))
                .collect(Collectors.groupingBy(
                        EtfPrice::getEtfId,
                        Collectors.toMap(
                                EtfPrice::getTradeDate,
                                Function.identity(),
                                (left, right) -> right,
                                LinkedHashMap::new
                        )
                ));

        // 카테고리별 ETF 목록을 만들어 카테고리 그룹 응답 생성에 사용한다.
        Map<Long, List<Etf>> etfsByCategoryId = groupEtfsByCategory(etfs);

        // 카테고리 표시 순서대로 일별 그룹과 ETF별 일별 변화율 목록을 만든다.
        List<BarometerViewGroup> groups = categories.stream()
                .map(category -> toDailyGroupResponse(
                        category,
                        etfsByCategoryId.getOrDefault(category.getId(), List.of()),
                        pricesByEtfId,
                        tradeDates
                ))
                .toList();

        // tradeDates는 프론트가 날짜 컬럼을 그릴 때 사용한다.
        return new ResBarometerEtfsGetPeriodsPath(
                BarometerPeriod.DAILY.name(),
                tradeDate,
                startDate,
                tradeDate,
                null,
                tradeDates,
                groups
        );
    }

    private ResBarometerEtfsGetPeriodsPath findWeeklyBarometer() {
        // 주별은 저장된 최신 거래일이 포함된 주의 월요일부터 최신 거래일까지 집계한다.
        LocalDate endDate = latestTradeDate();
        LocalDate startDate = endDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));

        // 현재 활성 ETF와 카테고리만 화면 대상이다.
        List<Etf> etfs = findActiveEtfs();
        List<EtfCategory> categories = etfCategoryDao.findAllActiveOrderByDisplayOrder();

        List<EtfPrice> prices = etfPriceDao.findAllByTradeDateBetween(startDate, endDate);
        if (prices.isEmpty()) {
            throw new NotFoundException("ETF price data not found. startDate=%s, endDate=%s".formatted(startDate, endDate));
        }
        List<EtfPrice> previousPrices = etfPriceDao.findAllByTradeDateBetween(
                startDate.minusWeeks(1), endDate.minusWeeks(1));
        Map<Long, List<EtfPrice>> pricesByEtfId = prices.stream().collect(Collectors.groupingBy(EtfPrice::getEtfId));
        Map<Long, List<EtfPrice>> previousByEtfId = previousPrices.stream().collect(Collectors.groupingBy(EtfPrice::getEtfId));
        long currentSessions = sessionCount(prices);
        long previousSessions = sessionCount(previousPrices);
        Map<Long, List<Etf>> etfsByCategoryId = groupEtfsByCategory(etfs);
        List<BarometerViewGroup> groups = categories.stream().map(category -> {
            List<BarometerViewItem> items = etfsByCategoryId.getOrDefault(category.getId(), List.of())
                    .stream().map(etf -> {
                        List<EtfPrice> current = pricesByEtfId.getOrDefault(etf.getId(), List.of());
                        List<EtfPrice> previous = previousByEtfId.getOrDefault(etf.getId(), List.of());
                        BigDecimal baseline = !previous.isEmpty() && previous.size() == previousSessions
                                && current.size() == currentSessions ? totalTradingValue(previous) : null;
                        return toAggregateItemResponse(etf, current, baseline);
                    }).toList();
            return new BarometerViewGroup(category.getId(), category.getName(), category.getItemLabel(), items);
        }).toList();

        return new ResBarometerEtfsGetPeriodsPath(
                BarometerPeriod.WEEKLY.name(),
                endDate,
                startDate,
                endDate,
                null,
                List.of(),
                groups
        );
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

    private BarometerViewGroup toRealtimeGroupResponse(
            final EtfCategory category,
            final List<Etf> etfs,
            final Map<Long, EtfRealtimeSnapshotItem> itemsByEtfId,
            final Map<Long, EtfRealtimeSnapshotItem> previousItemsByEtfId
    ) {
        List<BarometerViewItem> items = etfs.stream()
                .map(etf -> toRealtimeItemResponse(
                        etf,
                        itemsByEtfId.get(etf.getId()),
                        previousItemsByEtfId.get(etf.getId())
                ))
                .toList();
        return new BarometerViewGroup(category.getId(), category.getName(), category.getItemLabel(), items);
    }

    private BarometerViewGroup toDailyGroupResponse(
            final EtfCategory category,
            final List<Etf> etfs,
            final Map<Long, Map<LocalDate, EtfPrice>> pricesByEtfId,
            final List<LocalDate> tradeDates
    ) {
        // 그룹 안의 ETF마다 날짜별 변화율 목록을 채워 item 응답으로 변환한다.
        List<BarometerViewItem> items = etfs.stream()
                .map(etf -> toDailyItemResponse(etf, pricesByEtfId.getOrDefault(etf.getId(), Map.of()), tradeDates))
                .toList();
        return new BarometerViewGroup(category.getId(), category.getName(), category.getItemLabel(), items);
    }

    private long sessionCount(final List<EtfPrice> prices) {
        return prices.stream().map(EtfPrice::getTradeDate).distinct().count();
    }

    private BigDecimal totalTradingValue(final List<EtfPrice> prices) {
        return prices.stream().map(this::calculateTradingValue).reduce(BigDecimal.ZERO, BigDecimal::add);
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

    private BarometerViewItem toRealtimeItemResponse(
            final Etf etf,
            final EtfRealtimeSnapshotItem item,
            final EtfRealtimeSnapshotItem previousItem
    ) {
        if (item == null) {
            return new BarometerViewItem(
                    etf.getId(),
                    etf.getTicker(),
                    etf.getName(),
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    "WAITING",
                    null,
                    List.of()
            );
        }

        // 실시간 등락은 토스 응답값이 아니라 우리 앱의 직전 실시간 수집 가격 대비로 계산한다.
        BigDecimal change = calculateRealtimeChange(previousItem, item);
        BigDecimal changeRate = calculateRealtimeChangeRate(previousItem, item);

        return new BarometerViewItem(
                etf.getId(),
                etf.getTicker(),
                etf.getName(),
                item.getPrice(),
                null,
                change,
                changeRate,
                item.getVolume(),
                item.getTradingValue(),
                previousItem == null ? null : previousItem.getTradingValue(),
                item.getStatus().name(),
                item.getMessage(),
                List.of()
        );
    }

    private BigDecimal calculateRealtimeChange(final EtfRealtimeSnapshotItem previousItem, final EtfRealtimeSnapshotItem currentItem) {
        // 이전 가격이나 현재 가격이 없으면 비교할 수 없으므로 등락 금액을 비워둔다.
        if (previousItem == null
                || currentItem == null
                || previousItem.getPrice() == null
                || currentItem.getPrice() == null) {
            return null;
        }

        // 현재가 - 직전 수집가로 이전 수집 대비 가격 차이를 계산한다.
        return currentItem.getPrice()
                .subtract(previousItem.getPrice())
                .setScale(4, RoundingMode.HALF_UP);
    }

    private BigDecimal calculateRealtimeChangeRate(final EtfRealtimeSnapshotItem previousItem, final EtfRealtimeSnapshotItem currentItem) {
        // 직전 가격이 없거나 0이면 나눗셈 기준이 없으므로 등락률을 계산하지 않는다.
        if (previousItem == null
                || currentItem == null
                || previousItem.getPrice() == null
                || currentItem.getPrice() == null
                || previousItem.getPrice().compareTo(BigDecimal.ZERO) == 0) {
            return null;
        }

        // (현재가 - 직전 수집가) / 직전 수집가 * 100 으로 이전 수집 대비 등락률을 계산한다.
        return currentItem.getPrice()
                .subtract(previousItem.getPrice())
                .divide(previousItem.getPrice(), 6, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(4, RoundingMode.HALF_UP);
    }

    private BarometerViewItem toDailyItemResponse(
            final Etf etf,
            final Map<LocalDate, EtfPrice> pricesByDate,
            final List<LocalDate> tradeDates
    ) {
        // 프론트 일별 매트릭스가 날짜별 등락률을 바로 그릴 수 있도록 전체 날짜 컬럼의 값을 만든다.
        List<DailyChange> dailyChanges = toDailyChanges(pricesByDate, tradeDates);

        // item의 대표 가격은 가장 최근 거래일의 종가다.
        EtfPrice price = pricesByDate.get(tradeDates.getLast());
        if (price == null) {
            // 최신 거래일 가격이 없으면 item은 누락 상태지만 과거 날짜 변화율은 내려줄 수 있다.
            return new BarometerViewItem(
                    etf.getId(),
                    etf.getTicker(),
                    etf.getName(),
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    "MISSING",
                    null,
                    dailyChanges
            );
        }

        EtfPrice previousPrice = tradeDates.size() < 2 ? null : pricesByDate.get(tradeDates.get(tradeDates.size() - 2));
        // 최신 거래일 가격이 있으면 READY 상태로 내려주고, 날짜별 변화율 목록도 함께 내려준다.
        return new BarometerViewItem(
                etf.getId(),
                etf.getTicker(),
                etf.getName(),
                price.getClosePrice(),
                null,
                null,
                calculateDailyChangeRate(previousPrice, price),
                price.getVolume(),
                calculateTradingValue(price),
                previousPrice == null ? null : calculateTradingValue(previousPrice),
                "READY",
                null,
                dailyChanges
        );
    }

    private BarometerViewItem toAggregateItemResponse(final Etf etf, final List<EtfPrice> prices, final BigDecimal previousTradingValue) {
        if (prices.isEmpty()) {
            return new BarometerViewItem(
                    etf.getId(),
                    etf.getTicker(),
                    etf.getName(),
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    "MISSING",
                    null,
                    List.of()
            );
        }

        List<EtfPrice> sortedPrices = prices.stream()
                .sorted(Comparator.comparing(EtfPrice::getTradeDate))
                .toList();
        EtfPrice basePrice = sortedPrices.getFirst();
        EtfPrice latestPrice = sortedPrices.getLast();
        BigDecimal change = latestPrice.getClosePrice().subtract(basePrice.getClosePrice()).setScale(4, RoundingMode.HALF_UP);
        BigDecimal changeRate = basePrice.getClosePrice().compareTo(BigDecimal.ZERO) == 0
                ? null
                : change.divide(basePrice.getClosePrice(), 6, RoundingMode.HALF_UP)
                        .multiply(BigDecimal.valueOf(100))
                        .setScale(4, RoundingMode.HALF_UP);
        long volume = sortedPrices.stream()
                .mapToLong(EtfPrice::getVolume)
                .sum();
        BigDecimal tradingValue = totalTradingValue(sortedPrices)
                .setScale(4, RoundingMode.HALF_UP);

        return new BarometerViewItem(
                etf.getId(),
                etf.getTicker(),
                etf.getName(),
                latestPrice.getClosePrice(),
                basePrice.getClosePrice(),
                change,
                changeRate,
                volume,
                tradingValue,
                previousTradingValue,
                "READY",
                null,
                List.of()
        );
    }

    private List<Etf> findActiveEtfs() {
        List<Etf> etfs = etfDao.findAllActiveOrderByCategoryAndDisplayOrder();
        if (etfs.isEmpty()) {
            throw new NotFoundException("Active ETF not found");
        }
        return etfs;
    }

    private LocalDate latestTradeDate() {
        return etfPriceDao.findLatestTradeDate()
                .orElseThrow(() -> new NotFoundException("ETF price data not found"));
    }

    private List<LocalDate> recentTradeDates() {
        // DB에 저장된 최신 거래일을 기준일로 삼는다.
        LocalDate latestTradeDate = latestTradeDate();

        // 최신 거래일부터 뒤로 7개 평일을 만든다. 휴장일은 아래 DB 데이터 필터링에서 자연스럽게 빠진다.
        List<LocalDate> candidateDates = recentBusinessDates(latestTradeDate, DAILY_DATE_COLUMN_COUNT);
        LocalDate startDate = candidateDates.getFirst();

        // 후보 날짜 범위 안에 실제 저장 데이터가 있는 날짜만 화면 컬럼으로 사용한다.
        List<LocalDate> tradeDates = etfPriceDao.findAllByTradeDateBetween(startDate, latestTradeDate)
                .stream()
                .map(EtfPrice::getTradeDate)
                .filter(candidateDates::contains)
                .distinct()
                .sorted()
                .toList();
        if (tradeDates.isEmpty()) {
            throw new NotFoundException("ETF price data not found");
        }
        return tradeDates;
    }

    private List<LocalDate> recentBusinessDates(final LocalDate latestTradeDate, final int count) {
        List<LocalDate> dates = new ArrayList<>();
        LocalDate cursor = latestTradeDate;
        while (dates.size() < count) {
            // 현재 기준은 월~금이다. 미국 휴장일은 DB에 데이터가 없으면 표시 대상에서 제외된다.
            if (cursor.getDayOfWeek() != DayOfWeek.SATURDAY && cursor.getDayOfWeek() != DayOfWeek.SUNDAY) {
                dates.add(cursor);
            }
            cursor = cursor.minusDays(1);
        }
        return dates.reversed();
    }

    private List<DailyChange> toDailyChanges(
            final Map<LocalDate, EtfPrice> pricesByDate,
            final List<LocalDate> tradeDates
    ) {
        // 날짜 컬럼 순서대로 변화율을 계산한다. 첫 유효 가격은 비교 기준이 없으므로 등락률이 null이다.
        List<DailyChange> changes = new ArrayList<>();
        EtfPrice previousPrice = null;
        for (LocalDate tradeDate : tradeDates) {
            // 해당 ETF가 특정 날짜에 가격이 없으면 closePrice/changeRate 모두 null로 내려간다.
            EtfPrice currentPrice = pricesByDate.get(tradeDate);
            changes.add(new DailyChange(
                    tradeDate,
                    currentPrice == null ? null : currentPrice.getClosePrice(),
                    calculateDailyChangeRate(previousPrice, currentPrice)
            ));

            // 현재 날짜 가격이 있을 때만 다음 날짜의 비교 기준으로 갱신한다.
            if (currentPrice != null) {
                previousPrice = currentPrice;
            }
        }
        return changes;
    }

    private BigDecimal calculateDailyChangeRate(final EtfPrice previousPrice, final EtfPrice currentPrice) {
        // 비교할 전일 가격이나 당일 가격이 없으면 등락률을 계산할 수 없다.
        if (previousPrice == null
                || currentPrice == null
                || previousPrice.getClosePrice().compareTo(BigDecimal.ZERO) == 0) {
            return null;
        }

        // (당일 종가 - 전일 종가) / 전일 종가 * 100 으로 일별 등락률을 계산한다.
        return currentPrice.getClosePrice()
                .subtract(previousPrice.getClosePrice())
                .divide(previousPrice.getClosePrice(), 6, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(4, RoundingMode.HALF_UP);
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
}
