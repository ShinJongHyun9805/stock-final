package com.tf.stock.common.external.market;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public record UsMarketSession(
        LocalDate marketDate,
        OffsetDateTime regularMarketEndAt
) {
}
