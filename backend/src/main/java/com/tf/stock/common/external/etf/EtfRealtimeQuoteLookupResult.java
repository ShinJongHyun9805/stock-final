package com.tf.stock.common.external.etf;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EtfRealtimeQuoteLookupResult(
        String providerSymbol,
        LocalDateTime marketTime,
        BigDecimal price,
        BigDecimal change,
        BigDecimal changeRate,
        Long volume
) {
    public BigDecimal tradingValue() {
        if (price == null || volume == null) {
            return null;
        }
        return price.multiply(BigDecimal.valueOf(volume));
    }
}
