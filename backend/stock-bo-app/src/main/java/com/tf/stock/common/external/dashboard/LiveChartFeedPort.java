package com.tf.stock.common.external.dashboard;

import com.tf.stock.common.model.chart.LiveChartEvent;
import java.time.ZoneId;
import java.util.function.Consumer;

public interface LiveChartFeedPort {

    /** Selects a live chart and returns the action that releases that selection. */
    Runnable watch(String symbol, ZoneId exchangeZone, int minutes, long since, Consumer<LiveChartEvent> events);
}
