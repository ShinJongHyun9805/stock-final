package com.tf.stock.dao.data_source_default.model.entity.etf;

import com.tf.stock.common.domain.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(
        name = "etf_price",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_etf_price_etf_trade_date", columnNames = {"etf_id", "trade_date"})
        },
        indexes = {
                @Index(name = "idx_etf_price_trade_date", columnList = "trade_date"),
                @Index(name = "idx_etf_price_etf_id", columnList = "etf_id")
        }
)
public class EtfPrice extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "etf_price_id")
    private Long id;

    @Column(name = "etf_id", nullable = false)
    private Long etfId;

    @Column(name = "trade_date", nullable = false)
    private LocalDate tradeDate;

    @Column(name = "close_price", nullable = false, precision = 19, scale = 4)
    private BigDecimal closePrice;

    @Column(name = "volume", nullable = false)
    private Long volume;

    /**
     * ETF의 특정 거래일 종가와 거래량을 생성한다.
     */
    @Builder
    public EtfPrice(Long etfId, LocalDate tradeDate, BigDecimal closePrice, Long volume) {
        this.etfId = etfId;
        this.tradeDate = tradeDate;
        this.closePrice = closePrice;
        this.volume = volume;
    }

    /**
     * 같은 거래일의 종가와 거래량을 최신 수집값으로 갱신한다.
     */
    public void updatePrice(BigDecimal closePrice, Long volume) {
        this.closePrice = closePrice;
        this.volume = volume;
    }
}
