package com.tf.stock.handler.api.v1.au.collect.service;

import com.tf.stock.common.exception.NotFoundException;
import com.tf.stock.dao.data_source_default.CollectExecutionDao;
import com.tf.stock.dao.data_source_default.CollectExecutionItemDao;
import com.tf.stock.dao.data_source_default.model.entity.collect.CollectExecution;
import com.tf.stock.handler.api.v1.au.collect.dto.ResCollectExecutionsGetDetail;
import com.tf.stock.handler.api.v1.au.collect.dto.ResCollectExecutionsGetPathItems;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class V1AuCollectExecutionsService {

    private final CollectExecutionDao collectExecutionDao;
    private final CollectExecutionItemDao collectExecutionItemDao;

    /**
     * 수집 실행 이력을 단건 조회한다.
     */
    public ResCollectExecutionsGetDetail getDetail(final Long executionId) {
        // polling 화면에서 필요한 실행 상태만 DTO로 변환해 반환한다.
        return ResCollectExecutionsGetDetail.from(getExecution(executionId));
    }

    /**
     * 수집 실행 item 목록을 조회한다.
     */
    public List<ResCollectExecutionsGetPathItems> getPathItems(final Long executionId) {
        // 존재하지 않는 executionId로 item 목록을 조회하지 않도록 먼저 실행 이력을 확인한다.
        getExecution(executionId);

        // item은 생성 순서대로 조회해 ETF별 처리 결과를 안정적인 순서로 보여준다.
        return collectExecutionItemDao.findByCollectExecutionId(executionId)
                .stream()
                .map(ResCollectExecutionsGetPathItems::from)
                .toList();
    }

    /**
     * 최근 수집 실행 이력을 조회한다.
     */
    public List<ResCollectExecutionsGetDetail> getIndex() {
        // 실행 이력 화면 또는 새로고침 복구에서 쓸 수 있도록 최근 실행 20건을 반환한다.
        return collectExecutionDao.findRecent(20)
                .stream()
                .map(ResCollectExecutionsGetDetail::from)
                .toList();
    }

    private CollectExecution getExecution(final Long executionId) {
        // 잘못된 executionId는 명확한 404 응답으로 연결되게 한다.
        return collectExecutionDao.findById(executionId)
                .orElseThrow(() -> new NotFoundException("Collect execution not found: " + executionId));
    }
}
