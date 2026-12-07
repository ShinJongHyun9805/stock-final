package com.tf.stock.dao.data_source_default.model.entity.realtime;

import com.tf.stock.common.domain.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(
        name = "etf_realtime_snapshot_item",
        indexes = {
                @Index(name = "idx_etf_realtime_snapshot_item_snapshot_id", columnList = "snapshot_id"),
                @Index(name = "idx_etf_realtime_snapshot_item_etf_id", columnList = "etf_id")
        }
)
public class EtfRealtimeSnapshotItem extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "etf_realtime_snapshot_item_id")
    private Long id;

    @Column(name = "snapshot_id", nullable = false)
    private Long snapshotId;

    @Column(name = "etf_id", nullable = false)
    private Long etfId;

    @Column(name = "ticker", nullable = false, length = 20)
    private String ticker;

    @Column(name = "provider_symbol", nullable = false, length = 50)
    private String providerSymbol;

    @Column(name = "price", precision = 19, scale = 4)
    private BigDecimal price;

    @Column(name = "change_amount", precision = 19, scale = 4)
    private BigDecimal change;

    @Column(name = "change_rate", precision = 19, scale = 4)
    private BigDecimal changeRate;

    @Column(name = "volume")
    private Long volume;

    @Column(name = "trading_value", precision = 24, scale = 4)
    private BigDecimal tradingValue;

    @Column(name = "market_time")
    private LocalDateTime marketTime;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private CollectionItemStatus status;

    @Column(name = "message", columnDefinition = "TEXT")
    private String message;

    @Builder
    public EtfRealtimeSnapshotItem(
            Long snapshotId,
            Long etfId,
            String ticker,
            String providerSymbol,
            BigDecimal price,
            BigDecimal change,
            BigDecimal changeRate,
            Long volume,
            BigDecimal tradingValue,
            LocalDateTime marketTime,
            CollectionItemStatus status,
            String message
    ) {
        this.snapshotId = snapshotId;
        this.etfId = etfId;
        this.ticker = ticker;
        this.providerSymbol = providerSymbol;
        this.price = price;
        this.change = change;
        this.changeRate = changeRate;
        this.volume = volume;
        this.tradingValue = tradingValue;
        this.marketTime = marketTime;
        this.status = status;
        this.message = message;
    }
}
