package com.tf.stock.handler.api.v1.au.dashboard.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 대시보드 시장 지수 response.
 */
public record ResDashboardGetMarketIndices(
        String code,
        String name,
        String provider,
        String providerSymbol,
        LocalDate tradeDate,
        BigDecimal value,
        BigDecimal change,
        BigDecimal changeRate
) {
}
