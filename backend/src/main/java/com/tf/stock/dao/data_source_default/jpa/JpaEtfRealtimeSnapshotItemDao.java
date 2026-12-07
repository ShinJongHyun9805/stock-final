package com.tf.stock.dao.data_source_default.jpa;

import com.tf.stock.dao.data_source_default.EtfRealtimeSnapshotItemDao;
import com.tf.stock.dao.data_source_default.jpa.repository.EtfRealtimeSnapshotItemJpaRepository;
import com.tf.stock.dao.data_source_default.model.entity.realtime.EtfRealtimeSnapshotItem;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JpaEtfRealtimeSnapshotItemDao implements EtfRealtimeSnapshotItemDao {

    private final EtfRealtimeSnapshotItemJpaRepository etfRealtimeSnapshotItemJpaRepository;

    @Override
    public List<EtfRealtimeSnapshotItem> findAllBySnapshotId(Long snapshotId) {
        return etfRealtimeSnapshotItemJpaRepository.findAllBySnapshotId(snapshotId);
    }

    @Override
    public EtfRealtimeSnapshotItem save(EtfRealtimeSnapshotItem item) {
        return etfRealtimeSnapshotItemJpaRepository.save(item);
    }
}
