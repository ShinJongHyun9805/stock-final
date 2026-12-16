package com.tf.stock.common.manager.collect;

import com.tf.stock.common.external.etf.EtfClosingPriceLookupException;
import com.tf.stock.common.external.etf.EtfClosingPriceLookupPort;
import com.tf.stock.common.external.etf.EtfClosingPriceLookupResult;
import com.tf.stock.dao.data_source_default.EtfDao;
import com.tf.stock.dao.data_source_default.model.entity.collect.CollectExecution;
import com.tf.stock.dao.data_source_default.model.entity.collect.CollectExecutionItem;
import com.tf.stock.dao.data_source_default.model.entity.collect.CollectType;
import com.tf.stock.dao.data_source_default.model.entity.etf.Etf;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EtfPriceCollectionItemProcessorTest {

    @Mock
    private EtfDao etfDao;

    @Mock
    private EtfClosingPriceLookupPort etfClosingPriceLookupPort;

    @Mock
    private EtfPriceSaveService etfPriceSaveService;

    @Mock
    private CollectExecutionCommandService collectExecutionCommandService;

    @Test
    void processMarksItemSuccessWhenLookupAndSaveSucceed() {
        Etf etf = etf(10L, "ARKK");
        CollectExecutionItem item = item(100L, etf);
        List<EtfClosingPriceLookupResult> results = List.of(
                lookup(LocalDate.of(2026, 7, 6), "74.55"),
                lookup(LocalDate.of(2026, 7, 7), "77.10")
        );
        EtfPriceCollectionItemProcessor processor = processor();

        when(collectExecutionCommandService.markItemRunning(100L)).thenReturn(item);
        when(etfDao.findById(10L)).thenReturn(Optional.of(etf));
        when(etfClosingPriceLookupPort.findRecentDailyClosingPrices("TOSSINVEST", "ARKK", item.getToDate(), 5))
                .thenReturn(results);
        when(etfPriceSaveService.saveClosingPrices(etf, results)).thenReturn(new EtfPriceSaveResult(1, 1, 0));

        processor.process(100L, List.of());

        verify(collectExecutionCommandService).markItemSuccess(100L, 1, 1);
        verify(collectExecutionCommandService, never()).markItemFailed(100L, "closing price not found");
    }

    @Test
    void processMarksItemPartialFailedWhenSomeCandlesFailToSave() {
        Etf etf = etf(10L, "ARKK");
        CollectExecutionItem item = item(100L, etf);
        List<EtfClosingPriceLookupResult> results = List.of(lookup(LocalDate.of(2026, 7, 7), "77.10"));
        EtfPriceCollectionItemProcessor processor = processor();

        when(collectExecutionCommandService.markItemRunning(100L)).thenReturn(item);
        when(etfDao.findById(10L)).thenReturn(Optional.of(etf));
        when(etfClosingPriceLookupPort.findRecentDailyClosingPrices("TOSSINVEST", "ARKK", item.getToDate(), 5))
                .thenReturn(results);
        when(etfPriceSaveService.saveClosingPrices(etf, results)).thenReturn(new EtfPriceSaveResult(1, 0, 1));

        processor.process(100L, List.of());

        verify(collectExecutionCommandService).markItemPartialFailed(
                100L,
                1,
                0,
                1,
                "some candles were not saved"
        );
    }

    @Test
    void processMarksItemFailedWhenLookupReturnsEmptyResult() {
        Etf etf = etf(10L, "ARKK");
        CollectExecutionItem item = item(100L, etf);
        EtfPriceCollectionItemProcessor processor = processor();

        when(collectExecutionCommandService.markItemRunning(100L)).thenReturn(item);
        when(etfDao.findById(10L)).thenReturn(Optional.of(etf));
        when(etfClosingPriceLookupPort.findRecentDailyClosingPrices("TOSSINVEST", "ARKK", item.getToDate(), 5))
                .thenReturn(List.of());

        processor.process(100L, List.of());

        verify(collectExecutionCommandService).markItemFailed(100L, "closing price not found");
        verify(etfPriceSaveService, never()).saveClosingPrices(etf, List.of());
    }

    @Test
    void processMarksItemFailedWhenExceptionOccurs() {
        CollectExecutionItem item = item(100L, etf(10L, "ARKK"));
        EtfPriceCollectionItemProcessor processor = processor();

        when(collectExecutionCommandService.markItemRunning(100L)).thenReturn(item);
        when(etfDao.findById(10L)).thenThrow(new IllegalStateException("lookup broken"));

        processor.process(100L, List.of());

        verify(collectExecutionCommandService).markItemFailed(100L, "lookup broken");
    }

    @Test
    void processStoresLookupExceptionMessageAsItemFailureReason() {
        CollectExecutionItem item = item(100L, etf(10L, "XLI"));
        EtfPriceCollectionItemProcessor processor = processor();

        when(collectExecutionCommandService.markItemRunning(100L)).thenReturn(item);
        when(etfDao.findById(10L)).thenReturn(Optional.of(etf(10L, "XLI")));
        when(etfClosingPriceLookupPort.findRecentDailyClosingPrices("TOSSINVEST", "XLI", item.getToDate(), 5))
                .thenThrow(new EtfClosingPriceLookupException("Toss candles API failed. symbol=XLI, status=404"));

        processor.process(100L, List.of());

        verify(collectExecutionCommandService)
                .markItemFailed(100L, "Toss candles API failed. symbol=XLI, status=404");
    }

    @Test
    void processRetriesRateLimitLookupExceptionBeforeFailingItem() {
        Etf etf = etf(10L, "SOXX");
        CollectExecutionItem item = item(100L, etf);
        List<EtfClosingPriceLookupResult> results = List.of(lookup(LocalDate.of(2026, 7, 7), "301.10"));
        EtfPriceCollectionItemProcessor processor = processor();

        ReflectionTestUtils.setField(processor, "itemRetryCount", 1);
        ReflectionTestUtils.setField(processor, "retryBackoff", Duration.ZERO);

        when(collectExecutionCommandService.markItemRunning(100L)).thenReturn(item);
        when(etfDao.findById(10L)).thenReturn(Optional.of(etf));
        when(etfClosingPriceLookupPort.findRecentDailyClosingPrices("TOSSINVEST", "SOXX", item.getToDate(), 5))
                .thenThrow(new EtfClosingPriceLookupException("Toss candles API failed. symbol=SOXX, status=429"))
                .thenReturn(results);
        when(etfPriceSaveService.saveClosingPrices(etf, results)).thenReturn(new EtfPriceSaveResult(1, 0, 0));

        processor.process(100L, List.of());

        verify(etfClosingPriceLookupPort, times(2))
                .findRecentDailyClosingPrices("TOSSINVEST", "SOXX", item.getToDate(), 5);
        verify(collectExecutionCommandService).markItemSuccess(100L, 1, 0);
    }

    @Test
    void processDoesNotThrowWhenMarkItemRunningFails() {
        EtfPriceCollectionItemProcessor processor = processor();

        when(collectExecutionCommandService.markItemRunning(100L))
                .thenThrow(new IllegalStateException("item load failed"));

        assertThatNoException().isThrownBy(() -> processor.process(100L, List.of()));
        verify(collectExecutionCommandService).markItemFailed(100L, "item load failed");
    }

    @Test
    void processDoesNotThrowWhenFailureStatusUpdateAlsoFails() {
        EtfPriceCollectionItemProcessor processor = processor();

        when(collectExecutionCommandService.markItemRunning(100L))
                .thenThrow(new IllegalStateException("item load failed"));
        doThrow(new IllegalStateException("failure update failed"))
                .when(collectExecutionCommandService)
                .markItemFailed(100L, "item load failed");

        assertThatNoException().isThrownBy(() -> processor.process(100L, List.of()));
    }

    @Test
    void incrementalRequestsOnlyTheMissingDayEvenWhenLaterPricesExist() {
        Etf etf = etf(10L, "ARKK");
        var dates = List.of(2, 6, 7).stream().map(d -> LocalDate.of(2026, 7, d)).toList();
        var gap = CollectExecutionItem.create(item(100L, etf).getCollectExecution(), etf, dates.get(1), 1);
        var result = List.of(lookup(dates.get(1), "75.10"));
        when(collectExecutionCommandService.markItemRunning(100L)).thenReturn(gap);
        when(etfDao.findById(10L)).thenReturn(Optional.of(etf));
        when(etfClosingPriceLookupPort.findRecentDailyClosingPrices("TOSSINVEST", "ARKK", dates.get(1), 1))
                .thenReturn(result);
        when(etfPriceSaveService.saveMissing(etf, result, dates, 1, 1)).thenReturn(new EtfPriceSaveResult(1, 0, 0));
        processor().process(100L, dates);
        verify(collectExecutionCommandService).markItemSuccess(100L, 1, 0);
    }

    private EtfPriceCollectionItemProcessor processor() {
        return new EtfPriceCollectionItemProcessor(
                etfDao,
                List.of(etfClosingPriceLookupPort),
                etfPriceSaveService,
                collectExecutionCommandService
        );
    }

    private EtfClosingPriceLookupResult lookup(LocalDate tradeDate, String closePrice) {
        return new EtfClosingPriceLookupResult("ARKK", tradeDate, new BigDecimal(closePrice), new BigDecimal(closePrice),
                new BigDecimal(closePrice), new BigDecimal(closePrice), 1000L, "USD");
    }

    private CollectExecutionItem item(Long id, Etf etf) {
        CollectExecution execution = CollectExecution.create(
                CollectType.ETF_DAILY_PRICE,
                LocalDate.of(2026, 7, 7),
                5,
                1
        );
        setId(execution, 1L);
        CollectExecutionItem item = CollectExecutionItem.create(
                execution,
                etf,
                LocalDate.of(2026, 7, 7),
                5
        );
        setId(item, id);
        return item;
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

    private void setId(Object target, Long id) {
        try {
            Field field = target.getClass().getDeclaredField("id");
            field.setAccessible(true);
            field.set(target, id);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
