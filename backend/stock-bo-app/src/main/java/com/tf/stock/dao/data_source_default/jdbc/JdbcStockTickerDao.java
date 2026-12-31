package com.tf.stock.dao.data_source_default.jdbc;

import com.tf.stock.dao.data_source_default.StockTickerDao;
import com.tf.stock.dao.data_source_default.model.entity.catalog.StockTicker;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
public class JdbcStockTickerDao implements StockTickerDao {

    private static final RowMapper<StockTicker> TICKER_ROW = (row, rowNumber) -> new StockTicker(
            row.getString("symbol"), row.getString("name"), row.getString("english_name"), row.getString("market")
    );

    private final JdbcTemplate jdbc;

    @Override
    public boolean hasTickers() {
        return Boolean.TRUE.equals(jdbc.queryForObject("select exists (select 1 from stock_ticker)", Boolean.class));
    }

    @Override
    public Optional<StockTicker> findBySymbol(String symbol) {
        return jdbc.query("select symbol, name, english_name, market from stock_ticker where symbol = ?", TICKER_ROW, symbol)
                .stream().findFirst();
    }

    @Override
    public List<StockTicker> findByName(String name) {
        return jdbc.query("""
                select symbol, name, english_name, market from stock_ticker
                where lower(name) = lower(?) or lower(english_name) = lower(?)
                order by symbol
                """, TICKER_ROW, name, name);
    }

    @Override
    public List<StockTicker> findByNameStartingWith(String prefix) {
        String pattern = prefix.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        return jdbc.query("""
                select symbol, name, english_name, market from stock_ticker
                where lower(name) like lower(?) escape '!' or lower(english_name) like lower(?) escape '!'
                order by name, symbol limit 20
                """, TICKER_ROW, pattern, pattern);
    }

    @Override
    @Transactional
    public void insertAll(List<StockTicker> tickers) {
        jdbc.batchUpdate("""
                insert into stock_ticker (symbol, name, english_name, market) values (?, ?, ?, ?)
                on conflict do nothing
                """, tickers, 500, (statement, ticker) -> {
                    statement.setString(1, ticker.getSymbol());
                    statement.setString(2, ticker.getName());
                    statement.setString(3, ticker.getEnglishName());
                    statement.setString(4, ticker.getMarket());
                });
    }
}
