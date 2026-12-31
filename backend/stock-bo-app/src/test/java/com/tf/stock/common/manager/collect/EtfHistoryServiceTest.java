package com.tf.stock.common.manager.collect;

import com.tf.stock.common.external.etf.*;
import com.tf.stock.dao.data_source_default.*;
import com.tf.stock.dao.data_source_default.model.entity.etf.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class EtfHistoryServiceTest {
    private final EtfDao etfs = mock(EtfDao.class);
    private final EtfCategoryDao categories = mock(EtfCategoryDao.class);
    private final EtfPriceDao dao = mock(EtfPriceDao.class);
    private final EtfClosingPriceLookupPort port = mock(EtfClosingPriceLookupPort.class);
    private final HistoryPacer pacer = mock(HistoryPacer.class);
    private final EtfHistoryService service = new EtfHistoryService(etfs, categories, dao, port,
            new EtfPriceSaveService(dao), pacer, Runnable::run);
    private final LocalDate end = LocalDate.of(2026, 12, 16);
    private final LocalDate start = end.minusYears(3).plusDays(1);
    private final List<LocalDate> dates = start.datesUntil(end.plusDays(1))
            .filter(d -> d.getDayOfWeek().getValue() <= 5).toList();
    private final Map<Long,List<EtfPrice>> rows = new HashMap<>();

    private Etf etf(long id, String ticker, int count) {
        Etf etf = mock(Etf.class);
        when(etf.getId()).thenReturn(id);
        when(etf.getCategoryId()).thenReturn(1L);
        when(etf.getTicker()).thenReturn(ticker);
        when(etf.getProvider()).thenReturn("TOSSINVEST");
        when(etf.getProviderSymbol()).thenReturn(ticker);
        var list = new ArrayList<EtfPrice>();
        for (int i = dates.size() - count; i < dates.size(); i++) {
            var p = EtfPrice.builder().tradeDate(dates.get(i)).etfId(id).volume(12L).closePrice(BigDecimal.TEN).build();
            if (id == 1 || i >= dates.size() - 200) p.fillMissingPrices(BigDecimal.TEN, BigDecimal.TEN, BigDecimal.TEN);
            p.linkPreviousTradeDate(i == 0 ? start.minusDays(1) : dates.get(i - 1));
            list.add(p);
        }
        rows.put(id, list);
        return etf;
    }

    EtfHistoryServiceTest() throws InterruptedException {
        when(pacer.request(any())).thenAnswer(call -> call.<java.util.function.Supplier<?>>getArgument(0).get());
        var category = mock(EtfCategory.class);
        when(category.getId()).thenReturn(1L);
        when(categories.findAllActiveOrderByDisplayOrder()).thenReturn(List.of(category));
        var soxx = etf(1, "SOXX", dates.size());
        var targets = List.of(soxx, etf(2, "SPY", 0), etf(3, "XLK", 205), etf(4, "IBIT", 205));
        when(etfs.findAllActiveOrderByCategoryAndDisplayOrder()).thenReturn(targets);
        when(etfs.findByTicker("SOXX")).thenReturn(Optional.of(soxx));
        when(dao.findLatestTradeDate()).thenReturn(Optional.of(end));
        when(dao.findByEtfIdAndTradeDateBetween(anyLong(), any(), any())).thenAnswer(call -> rows.get(call.<Long>getArgument(0)).stream()
                .filter(p -> !p.getTradeDate().isBefore(call.getArgument(1)) && !p.getTradeDate().isAfter(call.getArgument(2))).toList());
        when(dao.save(any())).thenAnswer(call -> {
            EtfPrice p = call.getArgument(0);
            rows.get(p.getEtfId()).add(p);
            return p;
        });
    }

    @Test
    void skipsSoxxAndSpyPacesAcrossSymbolsAndResumesWithoutRepeatRequests() throws Exception {
        when(port.findRecentDailyClosingPrices(anyString(), anyString(), any(), anyInt())).thenAnswer(call -> {
            int limit = dates.indexOf(call.getArgument(2)) + 1;
            int size = call.getArgument(3);
            return dates.subList(limit - size, limit).stream().map(d ->
                    new EtfClosingPriceLookupResult(call.getArgument(1), d, BigDecimal.ONE, BigDecimal.TEN, BigDecimal.ONE,
                            BigDecimal.ONE, 50L, "USD")).toList();
        });
        var result = service.start();
        assertThat(result.status()).isEqualTo("SUCCESS");
        assertThat(result.completed()).isEqualTo(2);
        assertThat(result.repaired()).isEqualTo(10);
        assertThat(rows.get(3L)).hasSize(dates.size());
        assertThat(rows.get(3L).getFirst().getClosePrice()).isEqualTo(BigDecimal.TEN);
        assertThat(rows.get(3L).getFirst().getVolume()).isEqualTo(12);
        assertThat(rows.get(4L)).extracting(EtfPrice::getTradeDate).containsExactlyInAnyOrderElementsOf(
                dates.stream().filter(d -> !d.isBefore(LocalDate.of(2024, 1, 11))).toList());
        assertThat(service.start().requests()).isZero();
        var order = inOrder(pacer, port);
        for (String ticker : List.of("XLK", "IBIT")) {
            for (int i = 0; i < 3; i++) {
                order.verify(pacer).request(any());
                order.verify(port).findRecentDailyClosingPrices(eq("TOSSINVEST"), eq(ticker), any(), intThat(n -> n <= 200 && n > 0));
            }
        }
        verifyNoMoreInteractions(port, pacer);
    }

    @Test
    void stopsWholeBatchOnRateLimitWithoutSaving() {
        when(port.findRecentDailyClosingPrices(anyString(), anyString(), any(), anyInt()))
                .thenThrow(new EtfClosingPriceLookupException("status=429"));
        var result = service.start();
        assertThat(result.status()).isEqualTo("FAILED");
        assertThat(result.errors().getFirst()).contains("한도");
        verify(dao, never()).save(any());
        verify(port).findRecentDailyClosingPrices(eq("TOSSINVEST"), eq("XLK"), any(), eq(200));
        verifyNoMoreInteractions(port);
    }

    @Test
    void realPacerWaitsFiveSecondsAfterResponse() throws Exception {
        var source = mock(javax.sql.DataSource.class);
        var connection = mock(java.sql.Connection.class);
        var statement = mock(java.sql.Statement.class);
        when(source.getConnection()).thenReturn(connection);
        when(connection.createStatement()).thenReturn(statement);
        var real = new HistoryPacer(new org.springframework.jdbc.core.JdbcTemplate(source));
        var locked = new java.util.concurrent.atomic.AtomicBoolean();
        when(statement.execute("select pg_advisory_lock(73493, 5)")).thenAnswer(call -> {
            locked.set(true);
            return true;
        });
        var response = new java.util.concurrent.atomic.AtomicLong();
        when(statement.execute("select pg_advisory_unlock(73493, 5)")).thenAnswer(call -> {
            assertThat(System.nanoTime() - response.get()).isGreaterThanOrEqualTo(5_000_000_000L);
            return true;
        });
        assertThatThrownBy(() -> real.request(() -> {
            assertThat(locked.get()).isTrue();
            response.set(System.nanoTime());
            throw new IllegalStateException("limited");
        })).hasMessage("limited");
        verify(statement).execute("select pg_advisory_unlock(73493, 5)");
    }
}
