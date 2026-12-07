package com.tf.stock.dao.data_source_default.model.entity.collect;

import com.tf.stock.common.domain.BaseTimeEntity;
import com.tf.stock.dao.data_source_default.model.entity.etf.Etf;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(
        name = "collect_execution_item",
        indexes = {
                @Index(name = "idx_collect_execution_item_execution_id", columnList = "collect_execution_id"),
                @Index(name = "idx_collect_execution_item_etf_id", columnList = "etf_id"),
                @Index(name = "idx_collect_execution_item_status", columnList = "status")
        }
)
public class CollectExecutionItem extends BaseTimeEntity {

    /** 수집 실행 항목의 식별자다. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "collect_execution_item_id")
    private Long id;

    /** 이 item이 속한 수집 실행 이력이다. 단방향 ManyToOne으로만 연결한다. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "collect_execution_id", nullable = false)
    private CollectExecution collectExecution;

    /** 이 item이 수집할 ETF ID다. */
    @Column(name = "etf_id", nullable = false)
    private Long etfId;

    /** 실행 당시의 ETF 화면 티커다. */
    @Column(name = "ticker", nullable = false, length = 20)
    private String ticker;

    /** 실행 당시의 데이터 제공자 코드다. 예: TOSSINVEST. */
    @Column(name = "provider", nullable = false, length = 50)
    private String provider;

    /** 실행 당시 외부 API 조회에 사용할 provider 심볼이다. */
    @Column(name = "provider_symbol", nullable = false, length = 50)
    private String providerSymbol;

    /** 이 날짜까지의 최신 일봉을 저장한다는 기준 거래일이다. */
    @Column(name = "to_date", nullable = false)
    private LocalDate toDate;

    /** 이 ETF item에서 요청할 최근 일봉 개수다. */
    @Column(name = "candle_count", nullable = false)
    private int candleCount;

    /** ETF item의 처리 상태다. */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private CollectExecutionItemStatus status;

    /** 새로 insert한 etf_price row 개수다. */
    @Column(name = "saved_price_count", nullable = false)
    private int savedPriceCount;

    /** 기존 etf_price row를 update한 개수다. */
    @Column(name = "updated_price_count", nullable = false)
    private int updatedPriceCount;

    /** 저장하지 못한 candle 개수다. */
    @Column(name = "failed_price_count", nullable = false)
    private int failedPriceCount;

    /** ETF item 처리 중 발생한 오류 메시지다. 민감 정보는 저장하지 않는다. */
    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    /** 이 ETF item 처리를 시작한 시각이다. */
    @Column(name = "started_at")
    private LocalDateTime startedAt;

    /** 이 ETF item 처리를 종료한 시각이다. */
    @Column(name = "finished_at")
    private LocalDateTime finishedAt;

    /**
     * 수집 실행에 포함될 ETF 단위 item을 대기 상태로 생성한다.
     */
    public static CollectExecutionItem create(CollectExecution collectExecution, Etf etf, LocalDate toDate, int candleCount) {
        CollectExecutionItem item = new CollectExecutionItem();
        item.collectExecution = collectExecution;
        item.etfId = etf.getId();
        item.ticker = etf.getTicker();
        item.provider = etf.getProvider();
        item.providerSymbol = etf.getProviderSymbol();
        item.toDate = toDate;
        item.candleCount = candleCount;
        item.status = CollectExecutionItemStatus.PENDING;
        item.savedPriceCount = 0;
        item.updatedPriceCount = 0;
        item.failedPriceCount = 0;
        return item;
    }

    /**
     * 백그라운드 worker가 이 ETF item 처리를 시작했음을 기록한다.
     */
    public void markRunning() {
        this.status = CollectExecutionItemStatus.RUNNING;
        if (this.startedAt == null) {
            this.startedAt = LocalDateTime.now();
        }
    }

    /**
     * 이 ETF item의 모든 저장 대상 candle이 성공했음을 기록한다.
     */
    public void markSuccess(int savedPriceCount, int updatedPriceCount) {
        this.status = CollectExecutionItemStatus.SUCCESS;
        this.savedPriceCount = savedPriceCount;
        this.updatedPriceCount = updatedPriceCount;
        this.failedPriceCount = 0;
        this.errorMessage = null;
        this.finishedAt = LocalDateTime.now();
    }

    /**
     * 이 ETF item의 일부 candle만 저장됐음을 기록한다.
     */
    public void markPartialFailed(
            int savedPriceCount,
            int updatedPriceCount,
            int failedPriceCount,
            String errorMessage
    ) {
        this.status = CollectExecutionItemStatus.PARTIAL_FAILED;
        this.savedPriceCount = savedPriceCount;
        this.updatedPriceCount = updatedPriceCount;
        this.failedPriceCount = failedPriceCount;
        this.errorMessage = errorMessage;
        this.finishedAt = LocalDateTime.now();
    }

    /**
     * 이 ETF item이 저장 성공 없이 실패했음을 기록한다.
     */
    public void markFailed(String errorMessage) {
        this.status = CollectExecutionItemStatus.FAILED;
        this.savedPriceCount = 0;
        this.updatedPriceCount = 0;
        this.failedPriceCount = this.candleCount;
        this.errorMessage = errorMessage;
        this.finishedAt = LocalDateTime.now();
    }
}
