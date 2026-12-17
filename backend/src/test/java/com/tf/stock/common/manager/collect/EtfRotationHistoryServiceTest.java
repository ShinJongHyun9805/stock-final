package com.tf.stock.common.manager.collect;

import com.tf.stock.dao.data_source_default.EtfPriceDao;
import com.tf.stock.handler.api.v1.au.barometer.dto.*;
import com.tf.stock.handler.api.v1.au.barometer.service.V1AuBarometerEtfsService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class EtfRotationHistoryServiceTest {
    private final LocalDate date = LocalDate.of(2026, 12, 15);
    private final List<LocalDate> dates = List.of(date.minusDays(1), date);
    private final V1AuBarometerEtfsService barometer = mock(V1AuBarometerEtfsService.class);
    private final EtfPriceDao prices = mock(EtfPriceDao.class);

    @Test
    void insertsOnlyOnceForExactUsTradeDateWithBothEndpoints() throws Exception {
        var db = new DriverManagerDataSource("jdbc:h2:mem:rotation;MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", "");
        new ResourceDatabasePopulator(new ClassPathResource("sql/etf-rotation-history.sql")).execute(db);
        var jdbc = new JdbcTemplate(db);
        var service = new EtfRotationHistoryService(barometer, jdbc, prices);
        when(prices.findRecentTradeDates(date, 2)).thenReturn(dates);
        when(prices.findRecentTradeDates(date.plusDays(1), 2)).thenReturn(dates);
        when(barometer.getPeriodsPath(BarometerPeriod.DAILY, date))
                .thenReturn(view(item("BOTZ", -1, 200)))
                .thenReturn(view(item("BOTZ", -1, 200), item("SKYY", 2, 300),
                        item("XLV", 4, 250), item("XLK", -3, 150)));
        service.recordIfAbsent(date.plusDays(1));
        service.recordIfAbsent(date);
        assertThat(jdbc.queryForObject("select count(*) from etf_rotation_history", Integer.class)).isZero();
        service.recordIfAbsent(date);
        service.recordIfAbsent(date);
        verify(barometer, times(2)).getPeriodsPath(BarometerPeriod.DAILY, date);
        jdbc.queryForObject("select * from etf_rotation_history", (rs, i) -> {
            assertThat(rs.getDate("trade_date").toLocalDate()).isEqualTo(date);
            assertThat(rs.getString("from_ticker")).isEqualTo("XLK");
            assertThat(rs.getString("to_ticker")).isEqualTo("XLV");
            assertThat(rs.getString("from_sector")).isEqualTo("정보기술");
            assertThat(rs.getString("to_sector")).isEqualTo("헬스케어");
            assertThat(rs.getDouble("to_trading_value_growth")).isEqualTo(150);
            return true;
        });
        var next = date.plusDays(1);
        when(prices.findRecentTradeDates(next, 2)).thenReturn(List.of(date, next));
        when(barometer.getPeriodsPath(BarometerPeriod.DAILY, next)).thenReturn(
                new ResBarometerEtfsGetPeriodsPath("DAILY", next, date, next, List.of(date, next),
                        view(item("XLRE", -4, 300), item("VNQ", 2, 100), item("SKYY", 1, 150)).groups()));
        service.recordIfAbsent(next);
        var row = jdbc.queryForMap("select * from etf_rotation_history where trade_date=?", next);
        assertThat(row.get("from_ticker")).isEqualTo("XLRE,VNQ");
        assertThat((BigDecimal) row.get("from_change_rate")).isEqualByComparingTo("-2.5");
    }

    private ResBarometerEtfsGetPeriodsPath view(BarometerViewItem... items) {
        return new ResBarometerEtfsGetPeriodsPath("DAILY", date, dates.getFirst(), date, dates,
                List.of(new BarometerViewGroup(1L, "ETF", "ETF", List.of(items))));
    }

    private BarometerViewItem item(String ticker, int rate, int value) {
        return new BarometerViewItem(1L, ticker, ticker, null, null, null, BigDecimal.valueOf(rate),
                1L, BigDecimal.valueOf(value), BigDecimal.valueOf(100), "READY", null, List.of());
    }
}
