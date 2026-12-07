package com.tf.stock.common.external.etf;

import java.math.BigDecimal;
import java.time.LocalDate;

public record EtfClosingPriceLookupResult(
        String providerSymbol,
        LocalDate tradeDate,
        BigDecimal closePrice,
        Long volume,
        String currency
) {
}
