package com.tf.stock.dao.data_source_default.jpa.repository;

import com.tf.stock.dao.data_source_default.model.entity.realtime.EtfRealtimeSnapshotItem;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EtfRealtimeSnapshotItemJpaRepository extends JpaRepository<EtfRealtimeSnapshotItem, Long> {

    List<EtfRealtimeSnapshotItem> findAllBySnapshotId(Long snapshotId);
}
