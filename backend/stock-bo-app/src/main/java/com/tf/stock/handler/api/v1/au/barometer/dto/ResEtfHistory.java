package com.tf.stock.handler.api.v1.au.barometer.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ResEtfHistory(List<LocalDate> dates, List<Series> series) {
    public record Series(String ticker, List<Bar> bars) {}
    public record Bar(LocalDate date, LocalDate previousDate, BigDecimal open, BigDecimal high,
                      BigDecimal low, BigDecimal close, long volume) {}
}
