package com.tf.stock.dao.data_source_default;

import com.tf.stock.dao.data_source_default.model.entity.collect.CollectExecution;
import com.tf.stock.dao.data_source_default.model.entity.collect.CollectType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface CollectExecutionDao {

    /**
     * 수집 실행 이력을 저장한다.
     */
    CollectExecution save(CollectExecution execution);

    /**
     * 수집 실행 이력을 ID로 조회한다.
     */
    Optional<CollectExecution> findById(Long id);

    /**
     * 같은 수집 종류, 기준일, 캔들 개수로 아직 종료되지 않은 실행 이력을 조회한다.
     */
    Optional<CollectExecution> findRunningByCollectTypeAndToDateAndCandleCount(CollectType collectType, LocalDate toDate, int candleCount);

    /**
     * 최근 수집 실행 이력을 요청 시각 역순으로 조회한다.
     */
    List<CollectExecution> findRecent(int limit);
}
