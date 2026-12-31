package com.tf.stock.dao.data_source_default.jpa.repository;

import com.tf.stock.dao.data_source_default.model.entity.collect.CollectExecutionItem;
import com.tf.stock.dao.data_source_default.model.entity.collect.CollectExecutionItemStatus;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CollectExecutionItemJpaRepository extends JpaRepository<CollectExecutionItem, Long> {

    /**
     * 특정 수집 실행에 속한 item 목록을 ID 오름차순으로 조회한다.
     */
    List<CollectExecutionItem> findByCollectExecution_IdOrderByIdAsc(Long collectExecutionId);

    /**
     * 특정 수집 실행에 속한 item 중 지정한 상태의 item 목록을 ID 오름차순으로 조회한다.
     */
    List<CollectExecutionItem> findByCollectExecution_IdAndStatusOrderByIdAsc(
            Long collectExecutionId,
            CollectExecutionItemStatus status
    );

    /**
     * 특정 수집 실행에 속한 item 중 지정한 상태 목록에 해당하는 item 개수를 조회한다.
     */
    long countByCollectExecution_IdAndStatusIn(
            Long collectExecutionId,
            Collection<CollectExecutionItemStatus> statuses
    );

    /**
     * 특정 수집 실행에 속한 item 중 지정한 상태의 item 개수를 조회한다.
     */
    long countByCollectExecution_IdAndStatus(
            Long collectExecutionId,
            CollectExecutionItemStatus status
    );
}
