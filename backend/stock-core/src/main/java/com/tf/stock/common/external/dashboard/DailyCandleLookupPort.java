package com.tf.stock.common.external.dashboard;

import com.tf.stock.common.model.chart.DailyCandle;
import com.tf.stock.common.model.chart.MinuteCandle;
import java.time.LocalDate;
import java.util.List;

public interface DailyCandleLookupPort {

    List<DailyCandle> findDailyCandles(String symbol, LocalDate toDate, int count);

    List<MinuteCandle> findMinuteCandles(String symbol, int minutes, int count);

    class LookupException extends RuntimeException {
        public LookupException(Throwable cause) {
            super(cause);
        }
    }
}
