package com.tf.stock.handler.api.v1.au.collect.service;

import com.tf.stock.common.exception.NotFoundException;
import com.tf.stock.common.external.market.UsMarketCalendarLookupPort;
import com.tf.stock.common.external.market.UsMarketSession;
import com.tf.stock.common.manager.collect.EtfPriceCollectionWorker;
import com.tf.stock.common.manager.collect.EtfPricePlanner;
import com.tf.stock.dao.data_source_default.EtfPriceDao;
import com.tf.stock.dao.data_source_default.CollectExecutionDao;
import com.tf.stock.dao.data_source_default.CollectExecutionItemDao;
import com.tf.stock.dao.data_source_default.EtfCategoryDao;
import com.tf.stock.dao.data_source_default.EtfDao;
import com.tf.stock.dao.data_source_default.model.entity.collect.CollectExecution;
import com.tf.stock.dao.data_source_default.model.entity.collect.CollectExecutionItem;
import com.tf.stock.dao.data_source_default.model.entity.collect.CollectType;
import com.tf.stock.dao.data_source_default.model.entity.etf.Etf;
import com.tf.stock.dao.data_source_default.model.entity.etf.EtfCategory;
import com.tf.stock.handler.api.v1.au.collect.dto.ResCollectEtfPricesPostIndex;
import java.lang.reflect.Field;
import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class V1AuCollectEtfPricesServiceTest {

    @Mock
    private EtfDao etfDao;

    @Mock
    private EtfCategoryDao etfCategoryDao;

    @Mock
    private CollectExecutionDao collectExecutionDao;

    @Mock
    private CollectExecutionItemDao collectExecutionItemDao;

    @Mock
    private EtfPriceCollectionWorker etfPriceCollectionWorker;

    @Mock
    private UsMarketCalendarLookupPort usMarketCalendarLookupPort;

    @Mock
    private EtfPriceDao prices;
    @Mock
    private com.tf.stock.common.manager.collect.EtfRotationHistoryService rotationHistory;
    private V1AuCollectEtfPricesService service;

    @BeforeEach
    void setUp() {
        service = new V1AuCollectEtfPricesService(
                rotationHistory,
                new EtfPricePlanner(usMarketCalendarLookupPort, prices, org.mockito.Mockito.mock(com.tf.stock.common.external.etf.EtfClosingPriceLookupPort.class)),
                etfDao,
                etfCategoryDao,
                collectExecutionDao,
                collectExecutionItemDao,
                etfPriceCollectionWorker,
                usMarketCalendarLookupPort
        );
        ReflectionTestUtils.setField(service, "candleCount", 5);
        ReflectionTestUtils.setField(service, "marketCloseDelay", Duration.ofMinutes(5));
    }

    @Test
    @SuppressWarnings("unchecked")
    void startCreatesExecutionAndItemsWhenToDateIsProvided() {
        LocalDate toDate = LocalDate.of(2026, 7, 7);
        EtfCategory category = category(1L, "INNOVATION");
        Etf arkk = etf(10L, 1L, "ARKK");
        Etf qqq = etf(11L, 2L, "QQQ");

        when(collectExecutionDao.findRunningByCollectTypeAndToDateAndCandleCount(
                CollectType.ETF_DAILY_PRICE, toDate, 5
        )).thenReturn(Optional.empty());
        when(etfCategoryDao.findAllActiveOrderByDisplayOrder()).thenReturn(List.of(category));
        when(etfDao.findAllActiveOrderByCategoryAndDisplayOrder()).thenReturn(List.of(arkk, qqq));
        when(collectExecutionDao.save(any(CollectExecution.class))).thenAnswer(invocation -> {
            CollectExecution execution = invocation.getArgument(0);
            setId(execution, 100L);
            return execution;
        });
        when(collectExecutionItemDao.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));

        ResCollectEtfPricesPostIndex response = service.postIndex(toDate, true);

        assertThat(response.executionId()).isEqualTo(100L);
        assertThat(response.toDate()).isEqualTo(toDate);
        assertThat(response.candleCount()).isEqualTo(5);
        assertThat(response.totalCount()).isEqualTo(1);
        verify(etfPriceCollectionWorker).runAsync(100L, List.of());

        ArgumentCaptor<List<CollectExecutionItem>> itemsCaptor = ArgumentCaptor.forClass(List.class);
        verify(collectExecutionItemDao).saveAll(itemsCaptor.capture());
        assertThat(itemsCaptor.getValue())
                .extracting(CollectExecutionItem::getTicker)
                .containsExactly("ARKK");
    }

    @Test
    void startReturnsExistingRunningExecutionWithoutCreatingNewOne() {
        LocalDate toDate = LocalDate.of(2026, 7, 7);
        CollectExecution existing = execution(200L, toDate, 2);
        existing.markRunning();

        when(collectExecutionDao.findRunningByCollectTypeAndToDateAndCandleCount(
                CollectType.ETF_DAILY_PRICE, toDate, 5
        )).thenReturn(Optional.of(existing));

        ResCollectEtfPricesPostIndex response = service.postIndex(toDate, true);

        assertThat(response.executionId()).isEqualTo(200L);
        assertThat(response.status()).isEqualTo("RUNNING");
        verify(collectExecutionDao, never()).save(any());
        verify(etfPriceCollectionWorker, never()).runAsync(any(), any());
    }

    @Test
    void startUsesLatestCompletedUsMarketDateWhenToDateIsMissing() {
        LocalDate marketDate = LocalDate.now(ZoneId.of("America/New_York")).minusDays(1);
        OffsetDateTime closedAt = OffsetDateTime.now().minusHours(1);

        when(usMarketCalendarLookupPort.findSessions(LocalDate.now(ZoneId.of("America/New_York"))))
                .thenReturn(List.of(new UsMarketSession(marketDate, closedAt)));
        when(collectExecutionDao.findRunningByCollectTypeAndToDateAndCandleCount(
                CollectType.ETF_DAILY_PRICE, marketDate, 5
        )).thenReturn(Optional.empty());
        when(etfCategoryDao.findAllActiveOrderByDisplayOrder()).thenReturn(List.of(category(1L, "INNOVATION")));
        when(etfDao.findAllActiveOrderByCategoryAndDisplayOrder()).thenReturn(List.of(etf(10L, 1L, "ARKK")));
        when(collectExecutionDao.save(any(CollectExecution.class))).thenAnswer(invocation -> {
            CollectExecution execution = invocation.getArgument(0);
            setId(execution, 100L);
            return execution;
        });
        when(collectExecutionItemDao.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));

        ResCollectEtfPricesPostIndex response = service.postIndex(null, true);

        assertThat(response.toDate()).isEqualTo(marketDate);
    }

    @Test
    void startFailsWhenNoActiveEtfExistsInActiveCategories() {
        LocalDate toDate = LocalDate.of(2026, 7, 7);

        when(collectExecutionDao.findRunningByCollectTypeAndToDateAndCandleCount(
                CollectType.ETF_DAILY_PRICE, toDate, 5
        )).thenReturn(Optional.empty());
        when(etfCategoryDao.findAllActiveOrderByDisplayOrder()).thenReturn(List.of(category(1L, "INNOVATION")));
        when(etfDao.findAllActiveOrderByCategoryAndDisplayOrder()).thenReturn(List.of(etf(10L, 2L, "QQQ")));

        assertThatThrownBy(() -> service.postIndex(toDate, true))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Active ETF not found");
    }

    @Test
    void incrementalSkipsWorkerWhenLatestSessionAlreadyStored() {
        LocalDate date = LocalDate.of(2026, 7, 6);
        ReflectionTestUtils.setField(service, "candleCount", 1);
        when(usMarketCalendarLookupPort.findSessions(date)).thenReturn(List.of(
                new UsMarketSession(date.minusDays(4), OffsetDateTime.now()),
                new UsMarketSession(date, OffsetDateTime.now())));
        when(etfCategoryDao.findAllActiveOrderByDisplayOrder()).thenReturn(List.of(category(1L, "INNOVATION")));
        when(etfDao.findAllActiveOrderByCategoryAndDisplayOrder()).thenReturn(List.of(etf(10L, 1L, "ARKK")));
        when(prices.findStoredDates(date.minusDays(9), date)).thenReturn(List.of(
                new EtfPriceDao.StoredDate(10L, date, null)));
        when(collectExecutionDao.save(any())).thenAnswer(i -> i.getArgument(0));
        var response = service.postIndex(date, false);
        assertThat(response.status()).isEqualTo("SUCCESS");
        verify(rotationHistory).recordIfAbsent(date);
        assertThat(response.totalCount()).isZero();
        verify(etfPriceCollectionWorker, never()).runAsync(any(), any());
        verify(collectExecutionItemDao, never()).saveAll(any());
    }

    private CollectExecution execution(Long id, LocalDate toDate, int totalCount) {
        CollectExecution execution = CollectExecution.create(CollectType.ETF_DAILY_PRICE, toDate, 5, totalCount);
        setId(execution, id);
        return execution;
    }

    private EtfCategory category(Long id, String code) {
        EtfCategory category = EtfCategory.builder()
                .code(code)
                .name(code)
                .itemLabel("ETF")
                .displayOrder(1)
                .build();
        setId(category, id);
        return category;
    }

    private Etf etf(Long id, Long categoryId, String ticker) {
        Etf etf = Etf.builder()
                .categoryId(categoryId)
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
