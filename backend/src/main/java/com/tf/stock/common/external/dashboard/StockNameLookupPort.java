package com.tf.stock.common.external.dashboard;

import java.util.Optional;

public interface StockNameLookupPort {

    Optional<String> findName(String symbol);
}
