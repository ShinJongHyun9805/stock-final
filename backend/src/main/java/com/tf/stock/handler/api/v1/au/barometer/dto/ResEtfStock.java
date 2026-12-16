package com.tf.stock.handler.api.v1.au.barometer.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ResEtfStock(String symbol, String name, BigDecimal weight, LocalDate asOfDate) {}
