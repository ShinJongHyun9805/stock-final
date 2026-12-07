package com.tf.stock.dao.data_source_default.model.entity.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "stock_ticker")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StockTicker {

    @Id
    @Column(length = 20)
    private String symbol;

    @Column(nullable = false)
    private String name;

    @Column(name = "english_name")
    private String englishName;

    @Column(nullable = false, length = 12)
    private String market;

    public StockTicker(String symbol, String name, String englishName, String market) {
        this.symbol = symbol;
        this.name = name;
        this.englishName = englishName;
        this.market = market;
    }

    public String displayName() {
        return englishName != null ? englishName : name;
    }
}
