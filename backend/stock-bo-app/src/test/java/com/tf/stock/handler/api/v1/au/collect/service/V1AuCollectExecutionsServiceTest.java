package com.tf.stock.handler.api.v1.au.collect.service;

import com.tf.stock.dao.data_source_default.CollectExecutionDao;
import com.tf.stock.dao.data_source_default.CollectExecutionItemDao;
import com.tf.stock.dao.data_source_default.model.entity.collect.CollectExecution;
import com.tf.stock.dao.data_source_default.model.entity.collect.CollectExecutionItem;
import com.tf.stock.dao.data_source_default.model.entity.collect.CollectType;
import com.tf.stock.dao.data_source_default.model.entity.etf.Etf;
import com.tf.stock.handler.api.v1.au.collect.dto.ResCollectExecutionsGetDetail;
import com.tf.stock.handler.api.v1.au.collect.dto.ResCollectExecutionsGetPathItems;
import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class V1AuCollectExecutionsServiceTest {

    @Mock
    private CollectExecutionDao collectExecutionDao;

    @Mock
    private CollectExecutionItemDao collectExecutionItemDao;

    @Test
    void findExecutionReturnsExecutionResponse() {
        CollectExecution execution = execution(1L);
        V1AuCollectExecutionsService service = service();

        when(collectExecutionDao.findById(1L)).thenReturn(Optional.of(execution));

        ResCollectExecutionsGetDetail response = service.getDetail(1L);

        assertThat(response.executionId()).isEqualTo(1L);
        assertThat(response.collectType()).isEqualTo("ETF_DAILY_PRICE");
        assertThat(response.status()).isEqualTo("PENDING");
    }

    @Test
    void findItemsReturnsItemResponses() {
        CollectExecution execution = execution(1L);
        CollectExecutionItem item = item(10L, execution, "ARKK");
        V1AuCollectExecutionsService service = service();

        when(collectExecutionDao.findById(1L)).thenReturn(Optional.of(execution));
        when(collectExecutionItemDao.findByCollectExecutionId(1L)).thenReturn(List.of(item));

        List<ResCollectExecutionsGetPathItems> responses = service.getPathItems(1L);

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).executionId()).isEqualTo(1L);
        assertThat(responses.get(0).itemId()).isEqualTo(10L);
        assertThat(responses.get(0).ticker()).isEqualTo("ARKK");
    }

    @Test
    void findRecentExecutionsReturnsRecentResponses() {
        CollectExecution first = execution(1L);
        CollectExecution second = execution(2L);
        V1AuCollectExecutionsService service = service();

        when(collectExecutionDao.findRecent(20)).thenReturn(List.of(second, first));

        List<ResCollectExecutionsGetDetail> responses = service.getIndex();

        assertThat(responses)
                .extracting(ResCollectExecutionsGetDetail::executionId)
                .containsExactly(2L, 1L);
    }

    private V1AuCollectExecutionsService service() {
        return new V1AuCollectExecutionsService(collectExecutionDao, collectExecutionItemDao);
    }

    private CollectExecution execution(Long id) {
        CollectExecution execution = CollectExecution.create(
                CollectType.ETF_DAILY_PRICE,
                LocalDate.of(2026, 7, 7),
                5,
                1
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
