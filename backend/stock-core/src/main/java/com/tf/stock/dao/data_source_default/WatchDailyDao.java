package com.tf.stock.dao.data_source_default;

import com.tf.stock.common.external.etf.EtfClosingPriceLookupResult;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
public class WatchDailyDao {
    private final JdbcTemplate db;

    public record Target(String symbol, LocalDate lastDate) {}

    private static final String HISTORY = "WATCH_HISTORY_2Y";

    public List<Target> missing(LocalDate roster, LocalDate through) {
        return targets(roster, through, false, null);
    }

    public List<Target> historyTargets(LocalDate roster, LocalDate through, String ticker) {
        return targets(roster, through, true, ticker);
    }

    private List<Target> targets(LocalDate roster, LocalDate through, boolean history, String ticker) {
        if (!Boolean.TRUE.equals(db.queryForObject(
                "select to_regclass('public.etf_watch_stock') is not null", Boolean.class))) return List.of();
        return db.query("""
                with current_list as (
                    select etf_id, max(effective_date) effective_date
                    from etf_watch_stock join etf using (etf_id)
                    where active and effective_date <= ? group by etf_id
                ), symbols as (
                    select distinct stock_symbol from current_list join etf_watch_stock using(etf_id,effective_date)
                )
                select s.stock_symbol, max(p.trade_date) last_date from symbols s
                left join watch_daily_price p on p.stock_symbol=s.stock_symbol
                where not ? or (s.stock_symbol = ? and not exists (
                    select 1 from batch_run_item i where i.target_key=s.stock_symbol
                    and i.target_date=? and i.action_status='WATCH_SAVED' and i.message=?
                ))
                group by s.stock_symbol having ? or max(p.trade_date) is null or max(p.trade_date) < ?
                order by s.stock_symbol
                """, (rs, i) -> new Target(rs.getString(1), rs.getObject(2, LocalDate.class)),
                roster, history, ticker, through, HISTORY, history, through);
    }

    @Transactional
    public void save(long run, List<EtfClosingPriceLookupResult> rows) {
        saveRows(run, rows, null);
    }

    @Transactional
    public void saveHistory(long run, List<EtfClosingPriceLookupResult> rows) {
        saveRows(run, rows, HISTORY);
    }

    private void saveRows(long run, List<EtfClosingPriceLookupResult> rows, String message) {
        db.batchUpdate("""
                insert into watch_daily_price(stock_symbol, trade_date, open_price, high_price, low_price,
                    close_price, volume, currency) values (?,?,?,?,?,?,?,?)
                on conflict(stock_symbol,trade_date) do nothing
                """, rows, 200, (s, row) -> {
            s.setString(1, row.providerSymbol());
            s.setObject(2, row.tradeDate());
            s.setBigDecimal(3, row.openPrice());
            s.setBigDecimal(4, row.highPrice());
            s.setBigDecimal(5, row.lowPrice());
            s.setBigDecimal(6, row.closePrice());
            s.setLong(7, row.volume());
            s.setString(8, row.currency());
        });
        recordItem(run, rows.getFirst().providerSymbol(), true, message);
    }

    @Transactional
    public void fail(long run, String symbol, String reason) {
        recordItem(run, symbol, false, reason);
    }

    private void recordItem(long run, String symbol, boolean success, String reason) {
        db.update("""
                insert into batch_run_item(created_at,updated_at,action_status,batch_run_id,message,
                    status,target_date,target_key)
                select localtimestamp,localtimestamp,?,batch_run_id,?,?,target_date,?
                from batch_run where batch_run_id=?
                """, success ? "WATCH_SAVED" : "WATCH_FAILED", reason, success ? "SUCCESS" : "FAILED", symbol, run);
        db.update("""
                update batch_run set success_count=success_count+?,failed_count=failed_count+?,
                    updated_at=localtimestamp where batch_run_id=?
                """, success ? 1 : 0, success ? 0 : 1, run);
    }

}
