package com.tf.stock.common.manager.collect;

import com.tf.stock.common.exception.NotFoundException;
import com.tf.stock.dao.data_source_default.CollectExecutionDao;
import com.tf.stock.dao.data_source_default.CollectExecutionItemDao;
import com.tf.stock.dao.data_source_default.model.entity.collect.CollectExecution;
import com.tf.stock.dao.data_source_default.model.entity.collect.CollectExecutionItem;
import com.tf.stock.dao.data_source_default.model.entity.collect.CollectExecutionItemStatus;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CollectExecutionCommandService {

    private static final List<CollectExecutionItemStatus> PROCESSED_STATUSES = List.of(
            CollectExecutionItemStatus.SUCCESS,
            CollectExecutionItemStatus.PARTIAL_FAILED
    );

    private static final List<CollectExecutionItemStatus> FAILED_STATUSES = List.of(
            CollectExecutionItemStatus.PARTIAL_FAILED,
            CollectExecutionItemStatus.FAILED
    );

    private final EtfRotationHistoryService rotationHistory;
    private final CollectExecutionDao collectExecutionDao;
    private final CollectExecutionItemDao collectExecutionItemDao;

    /**
     * 수집 실행을 RUNNING 상태로 변경한다.
     */
    @Transactional
    public CollectExecution markExecutionRunning(Long executionId) {
        // 트랜잭션 안에서 조회한 엔티티는 영속 상태이므로 필드 변경 시 dirty checking 대상이 된다.
        CollectExecution execution = getExecution(executionId);

        // 별도 save 호출이 없어도 트랜잭션 종료 시점의 flush/commit 과정에서 변경분이 UPDATE로 반영된다.
        execution.markRunning();
        return execution;
    }

    /**
     * item 처리 결과를 집계해 수집 실행을 최종 상태로 변경한다.
     */
    @Transactional
    public void finishExecution(Long executionId) {
        // 실행 엔티티를 먼저 조회해 최종 집계값을 반영할 준비를 한다.
        CollectExecution execution = getExecution(executionId);

        // SUCCESS와 PARTIAL_FAILED는 적어도 일부 처리가 끝난 item으로 보고 성공 집계에 포함한다.
        int successCount = toInt(collectExecutionItemDao.countByCollectExecutionIdAndStatusIn(
                executionId,
                PROCESSED_STATUSES
        ));

        // PARTIAL_FAILED와 FAILED는 실패가 포함된 item으로 보고 실패 집계에 포함한다.
        int failedCount = toInt(collectExecutionItemDao.countByCollectExecutionIdAndStatusIn(
                executionId,
                FAILED_STATUSES
        ));

        // 집계 결과를 기준으로 execution의 SUCCESS/PARTIAL_FAILED/FAILED를 결정한다.
        execution.complete(successCount, failedCount);
        if (failedCount == 0 && successCount == execution.getTotalCount()) {
            rotationHistory.recordIfAbsent(execution.getToDate());
        }
    }

    /**
     * 처리 중인 수집 실행의 성공/실패 카운트를 갱신한다.
     */
    @Transactional
    public void refreshExecutionProgress(Long executionId) {
        // 폴링 화면에서 진행 숫자가 갱신되도록 현재 item 상태 기준으로 중간 집계를 계산한다.
        CollectExecution execution = getExecution(executionId);

        // SUCCESS와 PARTIAL_FAILED는 적어도 일부 처리가 끝난 item으로 보고 성공 집계에 포함한다.
        int successCount = toInt(collectExecutionItemDao.countByCollectExecutionIdAndStatusIn(
                executionId,
                PROCESSED_STATUSES
        ));

        // PARTIAL_FAILED와 FAILED는 실패가 포함된 item으로 보고 실패 집계에 포함한다.
        int failedCount = toInt(collectExecutionItemDao.countByCollectExecutionIdAndStatusIn(
                executionId,
                FAILED_STATUSES
        ));

        // 실행 상태는 RUNNING으로 유지하고, 화면에 보여줄 카운트만 갱신한다.
        execution.updateProgress(successCount, failedCount);
    }

    /**
     * 수집 실행 자체를 실패 상태로 변경한다.
     */
    @Transactional
    public void failExecution(Long executionId, String errorMessage) {
        // worker 자체가 더 진행될 수 없는 상황이면 execution 전체를 FAILED로 닫는다.
        CollectExecution execution = getExecution(executionId);
        execution.fail(sanitizeMessage(errorMessage));
    }

    /**
     * 수집 실행 item을 RUNNING 상태로 변경한다.
     */
    @Transactional
    public CollectExecutionItem markItemRunning(Long itemId) {
        // item 단위 작업 시작 시각과 RUNNING 상태를 기록한다.
        CollectExecutionItem item = getItem(itemId);
        item.markRunning();
        return item;
    }

    /**
     * 수집 실행 item을 SUCCESS 상태로 변경한다.
     */
    @Transactional
    public void markItemSuccess(Long itemId, int savedPriceCount, int updatedPriceCount) {
        // 저장/수정된 candle 개수를 item에 남기고 SUCCESS로 마감한다.
        CollectExecutionItem item = getItem(itemId);
        item.markSuccess(savedPriceCount, updatedPriceCount);
    }

    /**
     * 수집 실행 item을 PARTIAL_FAILED 상태로 변경한다.
     */
    @Transactional
    public void markItemPartialFailed(
            Long itemId,
            int savedPriceCount,
            int updatedPriceCount,
            int failedPriceCount,
            String errorMessage
    ) {
        // 일부 candle만 저장된 경우 성공/실패 개수를 모두 남겨 후속 확인이 가능하게 한다.
        CollectExecutionItem item = getItem(itemId);
        item.markPartialFailed(
                savedPriceCount,
                updatedPriceCount,
                failedPriceCount,
                sanitizeMessage(errorMessage)
        );
    }

    /**
     * 수집 실행 item을 FAILED 상태로 변경한다.
     */
    @Transactional
    public void markItemFailed(Long itemId, String errorMessage) {
        // 저장 성공이 하나도 없는 item은 실패 사유와 함께 FAILED로 마감한다.
        CollectExecutionItem item = getItem(itemId);
        item.markFailed(sanitizeMessage(errorMessage));
    }

    private CollectExecution getExecution(Long executionId) {
        // command service는 상태 변경 전 항상 현재 execution을 DB에서 조회한다.
        return collectExecutionDao.findById(executionId)
                .orElseThrow(() -> new NotFoundException("Collect execution not found: " + executionId));
    }

    private CollectExecutionItem getItem(Long itemId) {
        // item이 없으면 잘못된 실행 흐름이므로 명시적으로 NotFoundException을 던진다.
        return collectExecutionItemDao.findById(itemId)
                .orElseThrow(() -> new NotFoundException("Collect execution item not found: " + itemId));
    }

    private int toInt(long value) {
        // count 쿼리 결과는 long이지만 엔티티 집계 필드는 int라서 안전하게 변환한다.
        return Math.toIntExact(value);
    }

    private String sanitizeMessage(String message) {
        // 빈 문자열은 화면/DB에 의미가 없으므로 null로 정리한다.
        if (message == null || message.isBlank()) {
            return null;
        }
        return message;
    }
}
