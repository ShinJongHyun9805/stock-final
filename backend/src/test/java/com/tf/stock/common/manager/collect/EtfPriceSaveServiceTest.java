package com.tf.stock.common.manager.collect;

import com.tf.stock.common.external.etf.EtfClosingPriceLookupResult;
import com.tf.stock.dao.data_source_default.EtfPriceDao;
import com.tf.stock.dao.data_source_default.model.entity.etf.Etf;
import com.tf.stock.dao.data_source_default.model.entity.etf.EtfPrice;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EtfPriceSaveServiceTest {

    @Mock
    private EtfPriceDao etfPriceDao;

    @Test
    void saveClosingPricesInsertsUpdatesAndCountsInvalidResults() {
        Etf etf = etf(1L, "ARKK");
        EtfPrice existingPrice = EtfPrice.builder()
                .etfId(etf.getId())
                .tradeDate(LocalDate.of(2026, 7, 7))
                .closePrice(new BigDecimal("76.10"))
                .volume(2000L)
                .build();
        EtfPriceSaveService service = new EtfPriceSaveService(etfPriceDao);

        when(etfPriceDao.findByEtfIdAndTradeDate(etf.getId(), LocalDate.of(2026, 7, 6)))
                .thenReturn(Optional.empty());
        when(etfPriceDao.findByEtfIdAndTradeDate(etf.getId(), LocalDate.of(2026, 7, 7)))
                .thenReturn(Optional.of(existingPrice));

        EtfPriceSaveResult result = service.saveClosingPrices(etf, List.of(
                lookup(LocalDate.of(2026, 7, 6), "74.55", 1234L),
                lookup(LocalDate.of(2026, 7, 7), "77.10", 3000L),
                new EtfClosingPriceLookupResult("ARKK", LocalDate.of(2026, 7, 8), null, null, null, null, 4000L, "USD")
        ));

        assertThat(result.savedCount()).isEqualTo(1);
        assertThat(result.updatedCount()).isEqualTo(1);
        assertThat(result.failedCount()).isEqualTo(1);
        assertThat(existingPrice.getClosePrice()).isEqualByComparingTo(new BigDecimal("77.10"));
        assertThat(existingPrice.getVolume()).isEqualTo(3000L);

        ArgumentCaptor<EtfPrice> captor = ArgumentCaptor.forClass(EtfPrice.class);
        verify(etfPriceDao, times(2)).save(captor.capture());
        assertThat(captor.getAllValues())
                .extracting(EtfPrice::getTradeDate)
                .containsExactly(LocalDate.of(2026, 7, 6), LocalDate.of(2026, 7, 7));
    }

    @Test
    void saveLatestClosingPriceKeepsSingleResultStatusCompatibility() {
        Etf etf = etf(1L, "ARKK");
        EtfPriceSaveService service = new EtfPriceSaveService(etfPriceDao);

        when(etfPriceDao.findByEtfIdAndTradeDate(etf.getId(), LocalDate.of(2026, 7, 6)))
                .thenReturn(Optional.empty());

        String status = service.saveLatestClosingPrice(
                etf,
                lookup(LocalDate.of(2026, 7, 6), "74.55", 1234L)
        );

        assertThat(status).isEqualTo("SAVED");
        verify(etfPriceDao).save(any(EtfPrice.class));
    }

    @Test
    void repairsOnlyMissingFieldsAndInsertsNewSessionInTheSameRequest() {
        var dates = List.of(LocalDate.of(2026, 7, 6), LocalDate.of(2026, 7, 7));
        var old = EtfPrice.builder().etfId(1L).tradeDate(dates.getFirst())
                .openPrice(new BigDecimal("75.2")).closePrice(new BigDecimal("75.1")).volume(42L).build();
        when(etfPriceDao.findByEtfIdAndTradeDateBetween(1L, dates.getFirst(), dates.getLast()))
                .thenReturn(List.of(old));
        var service = new EtfPriceSaveService(etfPriceDao);
        var result = service.saveMissing(etf(1L, "ARKK"), List.of(
                lookup(dates.getFirst(), "75", 111L), lookup(dates.getLast(), "76", 222L)), dates, 0, 1);
        assertThat(result).isEqualTo(new EtfPriceSaveResult(1, 1, 0));
        assertThat(old.getPreviousTradeDate()).isNull();
        assertThat(old.getOpenPrice()).isEqualByComparingTo("75.2");
        assertThat(old.getClosePrice()).isEqualByComparingTo("75.1");
        assertThat(old.getVolume()).isEqualTo(42L);
        assertThat(old.getHighPrice()).isEqualByComparingTo("76");
        assertThat(old.getLowPrice()).isEqualByComparingTo("74.5");
        var saved = ArgumentCaptor.forClass(EtfPrice.class);
        verify(etfPriceDao).save(saved.capture());
        assertThat(saved.getValue().getPreviousTradeDate()).isEqualTo(dates.getFirst());
        assertThat(saved.getValue().getOpenPrice()).isEqualByComparingTo("76");
    }

    @Test
    void incrementalPlansSeparateGapsAndLinksAcrossHoliday() {
        var calendar = org.mockito.Mockito.mock(com.tf.stock.common.external.market.UsMarketCalendarLookupPort.class);
        var planner = new EtfPricePlanner(calendar, etfPriceDao, org.mockito.Mockito.mock(com.tf.stock.common.external.etf.EtfClosingPriceLookupPort.class));
        var dates = List.of(1, 2, 6, 7, 8, 9).stream().map(d -> LocalDate.of(2026, 7, d)).toList();
        for (int i = 1; i < dates.size(); i++) {
            when(calendar.findSessions(dates.get(i))).thenReturn(dates.subList(i - 1, i + 1).stream()
                    .map(d -> new com.tf.stock.common.external.market.UsMarketSession(d, java.time.OffsetDateTime.now())).toList());
        }
        var a = etf(1L, "ARKK");
        var b = etf(2L, "SPY");
        var fresh = etf(3L, "QQQ");
        var next = EtfPrice.builder().etfId(1L).tradeDate(dates.get(3)).build();
        var stored = new java.util.ArrayList<EtfPriceDao.StoredDate>();
        stored.add(new EtfPriceDao.StoredDate(1L, dates.get(1), null));
        stored.add(new EtfPriceDao.StoredDate(1L, next.getTradeDate(), null));
        dates.subList(1, 5).forEach(d -> stored.add(new EtfPriceDao.StoredDate(2L, d, null)));
        when(etfPriceDao.findStoredDates(dates.getLast().minusDays(17), dates.getLast())).thenReturn(stored);
        var plan = planner.plan(List.of(a, b, fresh), dates.getLast(), 5, false);
        assertThat(plan.dates()).isEqualTo(dates);
        assertThat(plan.ranges()).containsExactly(
                new EtfPricePlanner.Range(a, dates.get(2), 1),
                new EtfPricePlanner.Range(a, dates.get(5), 2),
                new EtfPricePlanner.Range(b, dates.get(5), 1),
                new EtfPricePlanner.Range(fresh, dates.get(5), 5));
        when(etfPriceDao.findByEtfIdAndTradeDate(1L, dates.get(3))).thenReturn(Optional.of(next));
        var service = new EtfPriceSaveService(etfPriceDao);
        var result = service.saveMissing(a, List.of(lookup(dates.get(1), "1", 1L),
                lookup(dates.get(2), "2", 2L)), dates, 2, 2);
        assertThat(result.savedCount()).isOne();
        var saved = ArgumentCaptor.forClass(EtfPrice.class);
        verify(etfPriceDao).save(saved.capture());
        assertThat(saved.getValue().getPreviousTradeDate()).isEqualTo(dates.get(1));
        assertThat(next.getPreviousTradeDate()).isEqualTo(dates.get(2));
        assertThat(service.saveMissing(a, List.of(lookup(dates.get(3), "3", 3L)), dates, 4, 5)
                .failedCount()).isEqualTo(2);
    }

    private EtfClosingPriceLookupResult lookup(LocalDate tradeDate, String closePrice, Long volume) {
        return new EtfClosingPriceLookupResult(
                "ARKK",
                tradeDate,
                new BigDecimal(closePrice),
                new BigDecimal(closePrice).add(BigDecimal.ONE),
                new BigDecimal(closePrice).subtract(new BigDecimal("0.5")),
                new BigDecimal(closePrice),
                volume,
                "USD"
        );
    }

    private Etf etf(Long id, String ticker) {
        Etf etf = Etf.builder()
                .categoryId(1L)
                .ticker(ticker)
                .name(ticker)
                .provider("TOSSINVEST")
                .providerSymbol(ticker)
                .displayOrder(1)
                .build();
        setId(etf, id);
        return etf;
    }

    private void setId(Etf etf, Long id) {
        try {
            Field field = Etf.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(etf, id);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
