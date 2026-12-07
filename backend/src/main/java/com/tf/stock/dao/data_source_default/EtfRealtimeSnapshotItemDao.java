package com.tf.stock.dao.data_source_default;

import com.tf.stock.dao.data_source_default.model.entity.realtime.EtfRealtimeSnapshotItem;
import java.util.List;

public interface EtfRealtimeSnapshotItemDao {

    List<EtfRealtimeSnapshotItem> findAllBySnapshotId(Long snapshotId);

    EtfRealtimeSnapshotItem save(EtfRealtimeSnapshotItem item);
}
