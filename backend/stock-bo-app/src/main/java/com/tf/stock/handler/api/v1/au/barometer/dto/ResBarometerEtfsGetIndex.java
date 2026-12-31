package com.tf.stock.handler.api.v1.au.barometer.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * ETF 바로미터 조회 API의 response.
 */
public record ResBarometerEtfsGetIndex(
        LocalDate tradeDate,
        List<BarometerGroup> groups
) {
}
