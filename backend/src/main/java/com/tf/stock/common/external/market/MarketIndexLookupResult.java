package com.tf.stock.common.external.market;

import java.math.BigDecimal;
import java.time.LocalDate;

public record MarketIndexLookupResult(
        String providerSymbol,
        LocalDate tradeDate,
        BigDecimal value,
        BigDecimal change,
        BigDecimal changeRate
) {
}
