package com.tf.stock.common.model.chart;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DailyCandle(
        LocalDate tradeDate,
        BigDecimal open,
        BigDecimal high,
        BigDecimal low,
        BigDecimal close,
        long volume,
        String currency
) {}
