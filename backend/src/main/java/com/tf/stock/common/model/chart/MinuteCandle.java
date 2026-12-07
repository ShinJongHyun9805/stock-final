package com.tf.stock.common.model.chart;

import java.math.BigDecimal;
import java.time.Instant;

public record MinuteCandle(Instant timestamp, Instant coveredUntil, BigDecimal open, BigDecimal high, BigDecimal low,
                           BigDecimal close, BigDecimal volume, String currency) {

    public MinuteCandle startingAt(Instant start) {
        return new MinuteCandle(start, coveredUntil, open, high, low, close, volume, currency);
    }

    public MinuteCandle append(MinuteCandle later) {
        return new MinuteCandle(timestamp, later.coveredUntil, open, high.max(later.high), low.min(later.low),
                later.close, volume.add(later.volume), currency);
    }
}
