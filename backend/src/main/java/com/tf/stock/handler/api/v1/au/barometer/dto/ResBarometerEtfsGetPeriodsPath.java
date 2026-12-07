package com.tf.stock.handler.api.v1.au.barometer.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record ResBarometerEtfsGetPeriodsPath(
        String period,
        LocalDate tradeDate,
        LocalDate startDate,
        LocalDate endDate,
        LocalDateTime snapshotAt,
        List<LocalDate> tradeDates,
        List<BarometerViewGroup> groups
) {
}
