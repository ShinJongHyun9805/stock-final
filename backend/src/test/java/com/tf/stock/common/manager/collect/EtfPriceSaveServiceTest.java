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
                new EtfClosingPriceLookupResult("ARKK", LocalDate.of(2026, 7, 8), null, 4000L, "USD")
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

    private EtfClosingPriceLookupResult lookup(LocalDate tradeDate, String closePrice, Long volume) {
        return new EtfClosingPriceLookupResult(
                "ARKK",
                tradeDate,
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
