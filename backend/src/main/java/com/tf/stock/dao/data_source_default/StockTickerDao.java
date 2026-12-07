package com.tf.stock.dao.data_source_default;

import com.tf.stock.dao.data_source_default.model.entity.catalog.StockTicker;
import java.util.List;
import java.util.Optional;

public interface StockTickerDao {

    boolean hasTickers();

    Optional<StockTicker> findBySymbol(String symbol);

    List<StockTicker> findByName(String name);

    List<StockTicker> findByNameStartingWith(String prefix);

    void insertAll(List<StockTicker> tickers);
}
