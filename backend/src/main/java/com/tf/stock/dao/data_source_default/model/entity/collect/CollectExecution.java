package com.tf.stock.dao.data_source_default.model.entity.collect;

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
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(
        name = "collect_execution",
        indexes = {
                @Index(name = "idx_collect_execution_type_to_date", columnList = "collect_type, to_date"),
                @Index(name = "idx_collect_execution_status", columnList = "status"),
                @Index(name = "idx_collect_execution_requested_at", columnList = "requested_at")
        }
)
public class CollectExecution extends BaseTimeEntity {

    /** 수집 실행 이력의 식별자다. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "collect_execution_id")
    private Long id;

    /** 실행한 수집 작업의 종류다. 예: ETF 일별 가격 수집. */
    @Enumerated(EnumType.STRING)
    @Column(name = "collect_type", nullable = false, length = 50)
    private CollectType collectType;

    /** 이 날짜까지의 최신 일봉을 수집한다는 기준 거래일이다. */
    @Column(name = "to_date", nullable = false)
    private LocalDate toDate;

    /** ETF마다 토스 캔들 API에서 요청할 최근 일봉 개수다. */
    @Column(name = "candle_count", nullable = false)
    private int candleCount;

    /** 수집 실행의 현재 상태다. */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private CollectExecutionStatus status;

    /** 이번 실행에서 처리할 전체 ETF item 개수다. */
    @Column(name = "total_count", nullable = false)
    private int totalCount;

    /** 성공으로 종료된 ETF item 개수다. */
    @Column(name = "success_count", nullable = false)
    private int successCount;

    /** 실패로 종료된 ETF item 개수다. */
    @Column(name = "failed_count", nullable = false)
    private int failedCount;

    /** 사용자가 수집을 요청한 시각이다. */
    @Column(name = "requested_at", nullable = false)
    private LocalDateTime requestedAt;

    /** 백그라운드 worker가 실제 수집을 시작한 시각이다. */
    @Column(name = "started_at")
    private LocalDateTime startedAt;

    /** 백그라운드 worker가 수집을 종료한 시각이다. */
    @Column(name = "finished_at")
    private LocalDateTime finishedAt;

    /** 실행 전체가 실패했을 때 남기는 오류 메시지다. 민감 정보는 저장하지 않는다. */
    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    /**
     * ETF 일별 가격 수집 실행 이력을 대기 상태로 생성한다.
     */
    public static CollectExecution create(CollectType collectType, LocalDate toDate, int candleCount, int totalCount) {
        CollectExecution execution = new CollectExecution();
        execution.collectType = collectType;
        execution.toDate = toDate;
        execution.candleCount = candleCount;
        execution.status = CollectExecutionStatus.PENDING;
        execution.totalCount = totalCount;
        execution.successCount = 0;
        execution.failedCount = 0;
        execution.requestedAt = LocalDateTime.now();
        return execution;
    }

    /**
     * 백그라운드 worker가 실행을 시작했음을 기록한다.
     */
    public void markRunning() {
        this.status = CollectExecutionStatus.RUNNING;
        if (this.startedAt == null) {
            this.startedAt = LocalDateTime.now();
        }
    }

    /**
     * item 처리 결과를 집계해서 실행의 최종 상태를 결정한다.
     */
    public void complete(int successCount, int failedCount) {
        this.successCount = successCount;
        this.failedCount = failedCount;
        this.finishedAt = LocalDateTime.now();
        this.errorMessage = null;

        if (successCount == 0 && failedCount > 0) {
            this.status = CollectExecutionStatus.FAILED;
        } else if (failedCount > 0) {
            this.status = CollectExecutionStatus.PARTIAL_FAILED;
        } else if (successCount > 0 || totalCount == 0) {
            this.status = CollectExecutionStatus.SUCCESS;
        } else {
            this.status = CollectExecutionStatus.FAILED;
        }
    }

    /**
     * 실행 중인 item 처리 개수를 갱신한다.
     */
    public void updateProgress(int successCount, int failedCount) {
        this.successCount = successCount;
        this.failedCount = failedCount;
    }

    /**
     * 실행 자체가 더 진행될 수 없는 실패 상태임을 기록한다.
     */
    public void fail(String errorMessage) {
        this.status = CollectExecutionStatus.FAILED;
        this.failedCount = this.totalCount - this.successCount;
        this.finishedAt = LocalDateTime.now();
        this.errorMessage = errorMessage;
    }

    /**
     * 중복 실행 방지 대상인 대기 또는 실행 중 상태인지 확인한다.
     */
    public boolean isRunning() {
        return this.status == CollectExecutionStatus.PENDING
                || this.status == CollectExecutionStatus.RUNNING;
    }
}
