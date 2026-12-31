package com.tf.stock.handler.api.v1.au.barometer.dto;

import java.math.BigDecimal;

/**
 * ETF 바로미터의 개별 ETF 가격 response.
 */
public record BarometerItem(
        Long etfId,
        String ticker,
        String name,
        BigDecimal closePrice,
        Long volume,
        BigDecimal tradingValue
) {
}
