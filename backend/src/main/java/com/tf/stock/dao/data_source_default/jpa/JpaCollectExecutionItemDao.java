package com.tf.stock.dao.data_source_default.jpa;

import com.tf.stock.dao.data_source_default.CollectExecutionItemDao;
import com.tf.stock.dao.data_source_default.jpa.repository.CollectExecutionItemJpaRepository;
import com.tf.stock.dao.data_source_default.model.entity.collect.CollectExecutionItem;
import com.tf.stock.dao.data_source_default.model.entity.collect.CollectExecutionItemStatus;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JpaCollectExecutionItemDao implements CollectExecutionItemDao {

    private final CollectExecutionItemJpaRepository collectExecutionItemJpaRepository;

    /**
     * 수집 실행 item을 저장한다.
     */
    @Override
    public CollectExecutionItem save(CollectExecutionItem item) {
        return collectExecutionItemJpaRepository.save(item);
    }

    /**
     * 수집 실행 item 목록을 저장한다.
     */
    @Override
    public List<CollectExecutionItem> saveAll(List<CollectExecutionItem> items) {
        return collectExecutionItemJpaRepository.saveAll(items);
    }

    /**
     * 수집 실행 item을 ID로 조회한다.
     */
    @Override
    public Optional<CollectExecutionItem> findById(Long id) {
        return collectExecutionItemJpaRepository.findById(id);
    }

    /**
     * 특정 수집 실행에 속한 item 목록을 조회한다.
     */
    @Override
    public List<CollectExecutionItem> findByCollectExecutionId(Long collectExecutionId) {
        return collectExecutionItemJpaRepository.findByCollectExecution_IdOrderByIdAsc(collectExecutionId);
    }

    /**
     * 특정 수집 실행에 속한 item 중 지정한 상태의 item 목록을 조회한다.
     */
    @Override
    public List<CollectExecutionItem> findByCollectExecutionIdAndStatus(
            Long collectExecutionId,
            CollectExecutionItemStatus status
    ) {
        return collectExecutionItemJpaRepository.findByCollectExecution_IdAndStatusOrderByIdAsc(
                collectExecutionId,
                status
        );
    }

    /**
     * 특정 수집 실행에 속한 item 중 지정한 상태 목록에 해당하는 item 개수를 조회한다.
     */
    @Override
    public long countByCollectExecutionIdAndStatusIn(
            Long collectExecutionId,
            Collection<CollectExecutionItemStatus> statuses
    ) {
        return collectExecutionItemJpaRepository.countByCollectExecution_IdAndStatusIn(
                collectExecutionId,
                statuses
        );
    }

    /**
     * 특정 수집 실행에 속한 item 중 지정한 상태의 item 개수를 조회한다.
     */
    @Override
    public long countByCollectExecutionIdAndStatus(
            Long collectExecutionId,
            CollectExecutionItemStatus status
    ) {
        return collectExecutionItemJpaRepository.countByCollectExecution_IdAndStatus(
                collectExecutionId,
                status
        );
    }
}
