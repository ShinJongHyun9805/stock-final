package com.tf.stock.handler.api.v1.au.barometer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.tf.stock.common.external.etf.EtfClosingPriceLookupPort;
import com.tf.stock.common.external.etf.EtfClosingPriceLookupResult;
import com.tf.stock.dao.data_source_default.EtfCategoryDao;
import com.tf.stock.dao.data_source_default.EtfDao;
import com.tf.stock.dao.data_source_default.EtfPriceDao;
import com.tf.stock.dao.data_source_default.model.entity.etf.Etf;
import com.tf.stock.dao.data_source_default.model.entity.etf.EtfCategory;
import com.tf.stock.dao.data_source_default.model.entity.etf.EtfPrice;
import com.tf.stock.handler.api.v1.au.barometer.dto.BarometerPeriod;
import com.tf.stock.handler.api.v1.au.barometer.dto.BarometerViewItem;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class BarometerPeriodTest {
    private final EtfDao etfs = mock(EtfDao.class);
    private final EtfCategoryDao categories = mock(EtfCategoryDao.class);
    private final EtfPriceDao prices = mock(EtfPriceDao.class);
    private final EtfClosingPriceLookupPort spy = mock(EtfClosingPriceLookupPort.class);
    private final V1AuBarometerEtfsService service =
            new V1AuBarometerEtfsService(etfs, categories, prices, spy);

    @Test
    void matchesSpyToStoredEtfDateAndUsesOneTwentySessionReturnWindow() {
        var date = LocalDate.of(2026, 12, 16);
        when(prices.findRecentTradeDates(date.plusDays(1), 1)).thenReturn(List.of(date));
        when(prices.findRecentTradeDates(date, 400)).thenReturn(date.minusDays(199).datesUntil(date.plusDays(1)).toList());
        var quote = new EtfClosingPriceLookupResult("SPY", date, null, null, null, BigDecimal.TEN, 100L, "USD");
        when(spy.findRecentDailyClosingPrices("TOSSINVEST", "SPY", date, 21)).thenReturn(List.of(quote));
        var result = service.getSpy(date.plusDays(1));
        assertThat(result).hasSize(1);
        assertThat(result.getFirst().tradeDate()).isEqualTo(date);
        assertThat(result.getFirst().close()).isEqualByComparingTo("10");
    }

    @Test
    void historyIncludesDailyOhlcvForRanking() {
        var date = LocalDate.of(2026, 12, 16);
        var etf = mock(Etf.class);
        var category = mock(EtfCategory.class);
        when(etf.getId()).thenReturn(1L);
        when(category.getId()).thenReturn(2L);
        when(etf.getCategoryId()).thenReturn(2L);
        when(etfs.findAllActiveOrderByCategoryAndDisplayOrder()).thenReturn(List.of(etf));
        when(categories.findAllActiveOrderByDisplayOrder()).thenReturn(List.of(category));
        when(prices.findRecentTradeDates(date, 1)).thenReturn(List.of(date));
        when(prices.findRecentTradeDates(date, 400)).thenReturn(List.of(date));
        when(prices.findAllByTradeDateBetween(date, date)).thenReturn(List.of(EtfPrice.builder()
                .etfId(1L).tradeDate(date).openPrice(BigDecimal.TEN).highPrice(BigDecimal.valueOf(14))
                .lowPrice(BigDecimal.valueOf(9)).closePrice(BigDecimal.valueOf(12)).volume(500L).build()));
        var bar = service.getHistory(date).series().getFirst().bars().getFirst();
        assertThat(bar.open()).isEqualByComparingTo("10");
        assertThat(bar.high()).isEqualByComparingTo("14");
        assertThat(bar.low()).isEqualByComparingTo("9");
        assertThat(bar.close()).isEqualByComparingTo("12");
        assertThat(bar.volume()).isEqualTo(500);
    }

    @Test
    void comparesTradingSessionsAcrossHolidayAndRejectsUnlinkedGaps() {
        List<LocalDate> dates = List.of(13, 16, 17, 18, 19, 20, 23, 24, 25, 27).stream()
                .map(day -> LocalDate.of(2026, 11, day)).toList();
        List<EtfPrice> rows = dates.stream().map(date -> EtfPrice.builder().etfId(1L).tradeDate(date)
                .closePrice(BigDecimal.valueOf(date.getDayOfMonth())).volume(10L).build()).toList();
        Etf etf = mock(Etf.class);
        EtfCategory category = mock(EtfCategory.class);
        when(etf.getId()).thenReturn(1L);
        when(category.getId()).thenReturn(2L);
        when(etf.getCategoryId()).thenReturn(2L);
        when(etfs.findAllActiveOrderByCategoryAndDisplayOrder()).thenReturn(List.of(etf));
        when(categories.findAllActiveOrderByDisplayOrder()).thenReturn(List.of(category));
        LocalDate end = dates.getLast();
        when(prices.findLatestTradeDate()).thenReturn(Optional.of(end));
        for (int count : List.of(2, 10)) {
            int start = dates.size() - count;
            when(prices.findRecentTradeDates(end, count)).thenReturn(dates.subList(start, dates.size()));
            when(prices.findAllByTradeDateBetween(dates.get(start), end)).thenReturn(rows.subList(start, rows.size()));
        }
        assertThat(item(BarometerPeriod.WEEKLY).status()).isEqualTo("MISSING");
        rows.getLast().linkPreviousTradeDate(dates.get(8));
        BarometerViewItem daily = item(BarometerPeriod.DAILY);
        assertThat(daily.basePrice()).isEqualByComparingTo("25");
        assertThat(daily.price()).isEqualByComparingTo("27");
        assertThat(daily.changeRate()).isEqualByComparingTo("8");
        BarometerViewItem weekly = item(BarometerPeriod.WEEKLY);
        assertThat(weekly.basePrice()).isEqualByComparingTo("16.6");
        assertThat(weekly.price()).isEqualByComparingTo("23.8");
        assertThat(weekly.previousTradingValue()).isEqualByComparingTo("166");
        assertThat(weekly.tradingValue()).isEqualByComparingTo("238");
    }

    private BarometerViewItem item(BarometerPeriod period) {
        return service.getPeriodsPath(period).groups().getFirst().items().getFirst();
    }
}
