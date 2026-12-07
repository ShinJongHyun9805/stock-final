package com.tf.stock.dao.data_source_default;

import com.tf.stock.dao.data_source_default.model.entity.realtime.EtfRealtimeSnapshot;
import java.util.Optional;

public interface EtfRealtimeSnapshotDao {

    Optional<EtfRealtimeSnapshot> findLatest();

    Optional<EtfRealtimeSnapshot> findPrevious(Long snapshotId);

    EtfRealtimeSnapshot save(EtfRealtimeSnapshot snapshot);
}
