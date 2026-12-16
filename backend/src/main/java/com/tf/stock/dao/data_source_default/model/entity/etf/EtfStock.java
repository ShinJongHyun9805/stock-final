package com.tf.stock.dao.data_source_default.model.entity.etf;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.hibernate.annotations.Immutable;

@Entity
@Immutable
@Table(name = "etf_stock")
public class EtfStock {
    @Id
    @Column(name = "etf_stock_id")
    private Long id;

    @Column(name = "etf_id", nullable = false)
    private Long etfId;

    @Column(name = "stock_symbol", length = 20, nullable = false)
    private String stockSymbol;

    @Column(name = "display_order", nullable = false)
    private short displayOrder;

    @Column(precision = 9, scale = 6)
    private BigDecimal weight;

    @Column(name = "as_of_date", nullable = false)
    private LocalDate asOfDate;
}
