package com.tf.stock.common.external.dashboard;

import com.tf.stock.dao.data_source_default.model.entity.catalog.StockTicker;
import java.util.List;

public interface StockTickerCatalogPort {

    boolean isConfigured();

    List<StockTicker> download();

    class LookupException extends RuntimeException {
        public LookupException(String message) {
            super(message);
        }

        public LookupException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
