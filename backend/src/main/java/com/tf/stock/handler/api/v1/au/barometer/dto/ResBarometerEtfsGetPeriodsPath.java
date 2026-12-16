package com.tf.stock.handler.api.v1.au.barometer.dto;

import java.time.LocalDate;
import java.util.List;

public record ResBarometerEtfsGetPeriodsPath(
        String period,
        LocalDate tradeDate,
        LocalDate startDate,
        LocalDate endDate,
        List<LocalDate> tradeDates,
        List<BarometerViewGroup> groups
) {
}
