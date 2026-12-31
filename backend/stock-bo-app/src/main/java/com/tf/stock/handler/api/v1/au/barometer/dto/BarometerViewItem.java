package com.tf.stock.handler.api.v1.au.barometer.dto;

import java.math.BigDecimal;
import java.util.List;

public record BarometerViewItem(
        Long etfId,
        String ticker,
        String name,
        BigDecimal price,
        BigDecimal basePrice,
        BigDecimal change,
        BigDecimal changeRate,
        Long volume,
        BigDecimal tradingValue,
        BigDecimal previousTradingValue,
        String status,
        String message,
        List<DailyChange> dailyChanges
) {
}
