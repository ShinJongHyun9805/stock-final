package com.tf.stock.common.manager.collect;

import com.tf.stock.dao.data_source_default.EtfPriceDao;
import com.tf.stock.handler.api.v1.au.barometer.dto.BarometerPeriod;
import com.tf.stock.handler.api.v1.au.barometer.dto.BarometerViewItem;
import com.tf.stock.handler.api.v1.au.barometer.service.V1AuBarometerEtfsService;
import java.io.IOException;
import java.math.BigDecimal;
import java.text.Collator;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Service
public class EtfRotationHistoryService {
    private static final double EPSILON = 1e-9;
    private final V1AuBarometerEtfsService barometer;
    private final JdbcTemplate jdbc;
    private final EtfPriceDao prices;
    private final List<Group> groups;

    record Group(String name, List<String> tickers) {}
    record Endpoint(String sector, String tickers, double rate, BigDecimal value, double growth) {
        double score() {
            return Math.abs(rate) * growth;
        }
    }

    public EtfRotationHistoryService(V1AuBarometerEtfsService barometer, JdbcTemplate jdbc, EtfPriceDao prices) throws IOException {
        this.prices = prices;
        this.barometer = barometer;
        this.jdbc = jdbc;
        try (var input = new ClassPathResource("etf-rotation-groups.json").getInputStream()) {
            groups = Arrays.asList(new ObjectMapper().readValue(input, Group[].class));
        }
    }

    @Transactional
    public void recordIfAbsent(LocalDate tradeDate) {
        if (Boolean.TRUE.equals(jdbc.queryForObject(
                "select exists(select 1 from etf_rotation_history where trade_date = ?)", Boolean.class, tradeDate))) {
            return;
        }
        var dates = prices.findRecentTradeDates(tradeDate, 2);
        if (dates.size() != 2 || !tradeDate.equals(dates.getLast())) return;
        var daily = barometer.getPeriodsPath(BarometerPeriod.DAILY, tradeDate);
        // 과거 날짜로 대체된 조회 결과를 요청일 이력으로 기록하지 않는다.
        if (!tradeDate.equals(daily.tradeDate())) return;
        var items = daily.groups().stream().flatMap(group -> group.items().stream())
                .collect(Collectors.toMap(item -> item.ticker().trim().toUpperCase(Locale.ROOT), Function.identity()));
        var candidates = groups.stream().map(group -> endpoint(group, items)).filter(Objects::nonNull)
                .sorted(Comparator.comparingDouble(Endpoint::score).reversed()
                        .thenComparing(Endpoint::sector, Collator.getInstance(Locale.KOREAN))).toList();
        var from = candidates.stream().filter(e -> e.rate() < -EPSILON).findFirst().orElse(null);
        var to = candidates.stream().filter(e -> e.rate() > EPSILON).findFirst().orElse(null);
        if (from == null || to == null) return;

        jdbc.update("""
                insert into etf_rotation_history
                    (trade_date, from_ticker, to_ticker, from_sector, to_sector, from_change_rate, to_change_rate,
                     from_trading_value, to_trading_value, from_trading_value_growth, to_trading_value_growth)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) on conflict do nothing
                """, tradeDate, from.tickers(), to.tickers(), from.sector(), to.sector(), from.rate(), to.rate(),
                from.value(), to.value(), from.growth(), to.growth());
    }

    // 일간 지도와 같이 비교 가능한 종목의 거래대금을 합산하고 당일 거래대금으로 등락률을 가중한다.
    private Endpoint endpoint(Group group, Map<String, BarometerViewItem> items) {
        var members = group.tickers().stream().filter(ticker -> {
            var item = items.get(ticker);
            return item != null && item.tradingValue() != null && item.previousTradingValue() != null
                    && item.tradingValue().signum() >= 0 && item.previousTradingValue().signum() >= 0;
        }).toList();
        BigDecimal value = BigDecimal.ZERO;
        double current = 0, previous = 0, weighted = 0, priced = 0;
        for (var ticker : members) {
            var item = items.get(ticker);
            value = value.add(item.tradingValue());
            double amount = item.tradingValue().doubleValue();
            current += amount;
            previous += item.previousTradingValue().doubleValue();
            if (item.changeRate() != null) {
                weighted += item.changeRate().doubleValue() * amount;
                priced += amount;
            }
        }
        if (previous <= 0 || priced <= 0) return null;
        double growth = 100 * (current / previous - 1);
        if (growth <= EPSILON) return null;
        return new Endpoint(group.name(), String.join(",", members), weighted / priced, value, growth);
    }
}
