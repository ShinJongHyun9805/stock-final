package com.tf.stock.common.model.chart;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Events delivered only to the dashboard displaying the active instrument. */
public sealed interface LiveChartEvent {

    record Status(State state) implements LiveChartEvent {}

    record Trade(LocalDate tradeDate, long timestamp, BigDecimal price, BigDecimal high,
                 BigDecimal low, BigDecimal open, String currency) implements LiveChartEvent {}

    record Snapshot(List<DailyCandle> candles, long requestedAt) implements LiveChartEvent {}

    record MinuteSnapshot(List<MinuteCandle> candles, long requestedAt) implements LiveChartEvent {}

    enum State {
        CONNECTING, LIVE, RECONNECTING, PAUSED, DISABLED, REJECTED, UNAVAILABLE;

        /** Whether the server will send any more events for this watch. */
        public boolean terminal() {
            return this == PAUSED || this == DISABLED || this == REJECTED || this == UNAVAILABLE;
        }
    }
}
