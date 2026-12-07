package com.tf.stock.dao.data_source_default.jpa;

import com.tf.stock.dao.data_source_default.EtfRealtimeSnapshotDao;
import com.tf.stock.dao.data_source_default.jpa.repository.EtfRealtimeSnapshotJpaRepository;
import com.tf.stock.dao.data_source_default.model.entity.realtime.EtfRealtimeSnapshot;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JpaEtfRealtimeSnapshotDao implements EtfRealtimeSnapshotDao {

    private final EtfRealtimeSnapshotJpaRepository etfRealtimeSnapshotJpaRepository;

    @Override
    public Optional<EtfRealtimeSnapshot> findLatest() {
        return etfRealtimeSnapshotJpaRepository.findFirstByOrderBySnapshotAtDescIdDesc();
    }

    @Override
    public Optional<EtfRealtimeSnapshot> findPrevious(Long snapshotId) {
        return etfRealtimeSnapshotJpaRepository.findFirstByIdLessThanOrderByIdDesc(snapshotId);
    }

    @Override
    public EtfRealtimeSnapshot save(EtfRealtimeSnapshot snapshot) {
        return etfRealtimeSnapshotJpaRepository.save(snapshot);
    }
}
