package com.tf.stock.dao.data_source_default.jpa.repository;

import com.tf.stock.dao.data_source_default.model.entity.collect.CollectExecution;
import com.tf.stock.dao.data_source_default.model.entity.collect.CollectExecutionStatus;
import com.tf.stock.dao.data_source_default.model.entity.collect.CollectType;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CollectExecutionJpaRepository extends JpaRepository<CollectExecution, Long> {

    /**
     * 같은 수집 종류, 기준일, 캔들 개수로 아직 종료되지 않은 실행 이력 중 가장 먼저 생성된 건을 조회한다.
     */
    Optional<CollectExecution> findFirstByCollectTypeAndToDateAndCandleCountAndStatusIn(
            CollectType collectType,
            LocalDate toDate,
            int candleCount,
            Collection<CollectExecutionStatus> statuses
    );

    /**
     * 최근 요청된 수집 실행 이력 20건을 조회한다.
     */
    List<CollectExecution> findTop20ByOrderByRequestedAtDesc();
}
