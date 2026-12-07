package com.tf.stock.handler.api.v1.au.dashboard.dto;

import com.tf.stock.dao.data_source_default.model.entity.catalog.StockTicker;

public record ResDashboardGetStockSearch(String symbol, String name, String market) {

    public static ResDashboardGetStockSearch from(StockTicker ticker) {
        return new ResDashboardGetStockSearch(ticker.getSymbol(), ticker.displayName(), ticker.getMarket());
    }
}
