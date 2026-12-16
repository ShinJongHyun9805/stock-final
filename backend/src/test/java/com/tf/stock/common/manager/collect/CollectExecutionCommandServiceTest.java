package com.tf.stock.common.manager.collect;

import com.tf.stock.dao.data_source_default.CollectExecutionDao;
import com.tf.stock.dao.data_source_default.CollectExecutionItemDao;
import com.tf.stock.dao.data_source_default.model.entity.collect.CollectExecution;
import com.tf.stock.dao.data_source_default.model.entity.collect.CollectExecutionItem;
import com.tf.stock.dao.data_source_default.model.entity.collect.CollectExecutionItemStatus;
import com.tf.stock.dao.data_source_default.model.entity.collect.CollectExecutionStatus;
import com.tf.stock.dao.data_source_default.model.entity.collect.CollectType;
import com.tf.stock.dao.data_source_default.model.entity.etf.Etf;
import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CollectExecutionCommandServiceTest {

    @Mock
    private CollectExecutionDao collectExecutionDao;

    @Mock
    private CollectExecutionItemDao collectExecutionItemDao;

    @Mock
    private EtfRotationHistoryService rotationHistory;

    @Test
    void recordsOnlyCompletedTradingDate() {
        var execution = execution(1L, 1);
        when(collectExecutionDao.findById(1L)).thenReturn(Optional.of(execution));
        when(collectExecutionItemDao.countByCollectExecutionIdAndStatusIn(any(Long.class), any()))
                .thenReturn(1L, 0L);
        service().finishExecution(1L);
        org.mockito.Mockito.verify(rotationHistory).recordIfAbsent(execution.getToDate());
    }

    @Test
    void markExecutionRunningChangesExecutionStatus() {
        CollectExecution execution = execution(1L, 3);
        CollectExecutionCommandService service = service();
        when(collectExecutionDao.findById(execution.getId())).thenReturn(Optional.of(execution));

        CollectExecution result = service.markExecutionRunning(execution.getId());

        assertThat(result.getStatus()).isEqualTo(CollectExecutionStatus.RUNNING);
        assertThat(result.getStartedAt()).isNotNull();
    }

    @Test
    void finishExecutionAggregatesItemStatuses() {
        CollectExecution execution = execution(1L, 3);
        CollectExecutionCommandService service = service();
        when(collectExecutionDao.findById(execution.getId())).thenReturn(Optional.of(execution));
        when(collectExecutionItemDao.countByCollectExecutionIdAndStatusIn(
                any(Long.class),
                org.mockito.ArgumentMatchers.<Collection<CollectExecutionItemStatus>>any()
        ))
                .thenReturn(2L, 1L);

        service.finishExecution(execution.getId());

        org.mockito.Mockito.verifyNoInteractions(rotationHistory);
        assertThat(execution.getStatus()).isEqualTo(CollectExecutionStatus.PARTIAL_FAILED);
        assertThat(execution.getSuccessCount()).isEqualTo(2);
        assertThat(execution.getFailedCount()).isEqualTo(1);
        assertThat(execution.getFinishedAt()).isNotNull();
    }

    @Test
    void markItemSuccessChangesItemStatusAndCounts() {
        CollectExecutionItem item = item(10L);
        CollectExecutionCommandService service = service();
        when(collectExecutionItemDao.findById(item.getId())).thenReturn(Optional.of(item));

        service.markItemSuccess(item.getId(), 2, 3);

        assertThat(item.getStatus()).isEqualTo(CollectExecutionItemStatus.SUCCESS);
        assertThat(item.getSavedPriceCount()).isEqualTo(2);
        assertThat(item.getUpdatedPriceCount()).isEqualTo(3);
        assertThat(item.getFailedPriceCount()).isZero();
    }

    @Test
    void markItemPartialFailedChangesItemStatusAndCounts() {
        CollectExecutionItem item = item(10L);
        CollectExecutionCommandService service = service();
        when(collectExecutionItemDao.findById(item.getId())).thenReturn(Optional.of(item));

        service.markItemPartialFailed(item.getId(), 1, 2, 1, "some candle failed");

        assertThat(item.getStatus()).isEqualTo(CollectExecutionItemStatus.PARTIAL_FAILED);
        assertThat(item.getSavedPriceCount()).isEqualTo(1);
        assertThat(item.getUpdatedPriceCount()).isEqualTo(2);
        assertThat(item.getFailedPriceCount()).isEqualTo(1);
        assertThat(item.getErrorMessage()).isEqualTo("some candle failed");
    }

    @Test
    void markItemFailedChangesItemStatusAndCounts() {
        CollectExecutionItem item = item(10L);
        CollectExecutionCommandService service = service();
        when(collectExecutionItemDao.findById(item.getId())).thenReturn(Optional.of(item));

        service.markItemFailed(item.getId(), "lookup failed");

        assertThat(item.getStatus()).isEqualTo(CollectExecutionItemStatus.FAILED);
        assertThat(item.getSavedPriceCount()).isZero();
        assertThat(item.getUpdatedPriceCount()).isZero();
        assertThat(item.getFailedPriceCount()).isEqualTo(item.getCandleCount());
        assertThat(item.getErrorMessage()).isEqualTo("lookup failed");
    }

    private CollectExecutionCommandService service() {
        return new CollectExecutionCommandService(rotationHistory, collectExecutionDao, collectExecutionItemDao);
    }

    private CollectExecution execution(Long id, int totalCount) {
        CollectExecution execution = CollectExecution.create(
                CollectType.ETF_DAILY_PRICE,
                LocalDate.of(2026, 7, 7),
                5,
                totalCount
        );
        setId(execution, id);
        return execution;
    }

    private CollectExecutionItem item(Long id) {
        CollectExecutionItem item = CollectExecutionItem.create(
                execution(1L, 1),
                etf(1L, "ARKK"),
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
