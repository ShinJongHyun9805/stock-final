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
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(
        name = "etf_realtime_snapshot",
        indexes = {
                @Index(name = "idx_etf_realtime_snapshot_at", columnList = "snapshot_at")
        }
)
public class EtfRealtimeSnapshot extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "etf_realtime_snapshot_id")
    private Long id;

    @Column(name = "snapshot_at", nullable = false)
    private LocalDateTime snapshotAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private CollectionStatus status;

    @Column(name = "total_count", nullable = false)
    private int totalCount;

    @Column(name = "success_count", nullable = false)
    private int successCount;

    @Column(name = "failed_count", nullable = false)
    private int failedCount;

    @Builder
    public EtfRealtimeSnapshot(int totalCount) {
        this.snapshotAt = LocalDateTime.now();
        this.status = CollectionStatus.RUNNING;
        this.totalCount = totalCount;
    }

    public void complete(int successCount, int failedCount) {
        this.successCount = successCount;
        this.failedCount = failedCount;
        if (successCount == 0) {
            this.status = CollectionStatus.FAILED;
        } else if (failedCount > 0) {
            this.status = CollectionStatus.PARTIAL_FAILED;
        } else {
            this.status = CollectionStatus.SUCCESS;
        }
    }
}
