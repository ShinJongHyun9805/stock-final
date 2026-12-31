package com.tf.stock.common.manager.collect;

import com.tf.stock.dao.data_source_default.CollectExecutionItemDao;
import com.tf.stock.dao.data_source_default.model.entity.collect.CollectExecution;
import com.tf.stock.dao.data_source_default.model.entity.collect.CollectExecutionItem;
import com.tf.stock.dao.data_source_default.model.entity.collect.CollectType;
import com.tf.stock.dao.data_source_default.model.entity.etf.Etf;
import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EtfPriceCollectionWorkerTest {

    @Mock
    private CollectExecutionItemDao collectExecutionItemDao;

    @Mock
    private CollectExecutionCommandService collectExecutionCommandService;

    @Mock
    private EtfPriceCollectionItemProcessor itemProcessor;

    @Test
    void runAsyncProcessesItemsAndFinishesExecution() {
        EtfPriceCollectionWorker worker = new EtfPriceCollectionWorker(
                collectExecutionItemDao,
                collectExecutionCommandService,
                itemProcessor
        );
        CollectExecution execution = execution(1L);
        CollectExecutionItem first = item(10L, execution, "ARKK");
        CollectExecutionItem second = item(11L, execution, "QQQ");

        when(collectExecutionItemDao.findByCollectExecutionId(1L)).thenReturn(List.of(first, second));

        worker.runAsync(1L, List.of());

        InOrder inOrder = Mockito.inOrder(collectExecutionCommandService, itemProcessor);
        inOrder.verify(collectExecutionCommandService).markExecutionRunning(1L);
        inOrder.verify(itemProcessor).process(10L, List.of());
        inOrder.verify(collectExecutionCommandService).refreshExecutionProgress(1L);
        inOrder.verify(itemProcessor).process(11L, List.of());
        inOrder.verify(collectExecutionCommandService).refreshExecutionProgress(1L);
        verify(collectExecutionCommandService).finishExecution(1L);
    }

    private CollectExecution execution(Long id) {
        CollectExecution execution = CollectExecution.create(
                CollectType.ETF_DAILY_PRICE,
                LocalDate.of(2026, 7, 7),
                5,
                2
        );
        setId(execution, id);
        return execution;
    }

    private CollectExecutionItem item(Long id, CollectExecution execution, String ticker) {
        CollectExecutionItem item = CollectExecutionItem.create(
                execution,
                etf(id, ticker),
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
