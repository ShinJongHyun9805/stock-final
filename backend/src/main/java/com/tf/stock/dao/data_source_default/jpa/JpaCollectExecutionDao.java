package com.tf.stock.dao.data_source_default.jpa;

import com.tf.stock.dao.data_source_default.CollectExecutionDao;
import com.tf.stock.dao.data_source_default.jpa.repository.CollectExecutionJpaRepository;
import com.tf.stock.dao.data_source_default.model.entity.collect.CollectExecution;
import com.tf.stock.dao.data_source_default.model.entity.collect.CollectExecutionStatus;
import com.tf.stock.dao.data_source_default.model.entity.collect.CollectType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JpaCollectExecutionDao implements CollectExecutionDao {

    private static final List<CollectExecutionStatus> RUNNING_STATUSES = List.of(
            CollectExecutionStatus.PENDING,
            CollectExecutionStatus.RUNNING
    );

    private final CollectExecutionJpaRepository collectExecutionJpaRepository;

    /**
     * 수집 실행 이력을 저장한다.
     */
    @Override
    public CollectExecution save(CollectExecution execution) {
        return collectExecutionJpaRepository.save(execution);
    }

    /**
     * 수집 실행 이력을 ID로 조회한다.
     */
    @Override
    public Optional<CollectExecution> findById(Long id) {
        return collectExecutionJpaRepository.findById(id);
    }

    /**
     * 같은 수집 종류, 기준일, 캔들 개수로 대기 또는 실행 중인 이력을 조회한다.
     */
    @Override
    public Optional<CollectExecution> findRunningByCollectTypeAndToDateAndCandleCount(
            CollectType collectType,
            LocalDate toDate,
            int candleCount
    ) {
        return collectExecutionJpaRepository.findFirstByCollectTypeAndToDateAndCandleCountAndStatusIn(
                collectType,
                toDate,
                candleCount,
                RUNNING_STATUSES
        );
    }

    /**
     * 최근 수집 실행 이력을 요청 시각 역순으로 조회한다.
     */
    @Override
    public List<CollectExecution> findRecent(int limit) {
        if (limit <= 0) {
            return List.of();
        }
        return collectExecutionJpaRepository.findTop20ByOrderByRequestedAtDesc()
                .stream()
                .limit(limit)
                .toList();
    }
}
