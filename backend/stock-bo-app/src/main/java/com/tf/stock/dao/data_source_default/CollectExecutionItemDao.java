package com.tf.stock.dao.data_source_default;

import com.tf.stock.dao.data_source_default.model.entity.collect.CollectExecutionItem;
import com.tf.stock.dao.data_source_default.model.entity.collect.CollectExecutionItemStatus;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CollectExecutionItemDao {

    /**
     * 수집 실행 item을 저장한다.
     */
    CollectExecutionItem save(CollectExecutionItem item);

    /**
     * 수집 실행 item 목록을 저장한다.
     */
    List<CollectExecutionItem> saveAll(List<CollectExecutionItem> items);

    /**
     * 수집 실행 item을 ID로 조회한다.
     */
    Optional<CollectExecutionItem> findById(Long id);

    /**
     * 특정 수집 실행에 속한 item 목록을 조회한다.
     */
    List<CollectExecutionItem> findByCollectExecutionId(Long collectExecutionId);

    /**
     * 특정 수집 실행에 속한 item 중 지정한 상태의 item 목록을 조회한다.
     */
    List<CollectExecutionItem> findByCollectExecutionIdAndStatus(
            Long collectExecutionId,
            CollectExecutionItemStatus status
    );

    /**
     * 특정 수집 실행에 속한 item 중 지정한 상태 목록에 해당하는 item 개수를 조회한다.
     */
    long countByCollectExecutionIdAndStatusIn(
            Long collectExecutionId,
            Collection<CollectExecutionItemStatus> statuses
    );

    /**
     * 특정 수집 실행에 속한 item 중 지정한 상태의 item 개수를 조회한다.
     */
    long countByCollectExecutionIdAndStatus(
            Long collectExecutionId,
            CollectExecutionItemStatus status
    );
}
