package com.tf.stock.dao.data_source_default.jpa.repository;

import com.tf.stock.dao.data_source_default.model.entity.realtime.EtfRealtimeSnapshot;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EtfRealtimeSnapshotJpaRepository extends JpaRepository<EtfRealtimeSnapshot, Long> {

    Optional<EtfRealtimeSnapshot> findFirstByOrderBySnapshotAtDescIdDesc();

    Optional<EtfRealtimeSnapshot> findFirstByIdLessThanOrderByIdDesc(Long id);
}
