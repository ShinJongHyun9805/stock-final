package com.tf.stock.dao.data_source_default;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface EtfStockView {
    String getSymbol();
    String getName();
    BigDecimal getWeight();
    LocalDate getAsOfDate();
}
