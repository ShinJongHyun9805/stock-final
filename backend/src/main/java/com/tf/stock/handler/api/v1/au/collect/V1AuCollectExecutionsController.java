package com.tf.stock.handler.api.v1.au.collect;

import com.tf.stock.handler.api.v1.au.collect.docs.V1AuCollectExecutionsApiDocs;
import com.tf.stock.handler.api.v1.au.collect.dto.ResCollectExecutionsGetDetail;
import com.tf.stock.handler.api.v1.au.collect.dto.ResCollectExecutionsGetPathItems;
import com.tf.stock.handler.api.v1.au.collect.service.V1AuCollectExecutionsService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 수집 이력 요청을 처리한다. */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/collect/executions")
public class V1AuCollectExecutionsController implements V1AuCollectExecutionsApiDocs {

    private final V1AuCollectExecutionsService collectExecutionQueryService;

    /**
     * 최근 수집 실행 이력을 조회한다.
     */
    @Override
    @GetMapping
    public List<ResCollectExecutionsGetDetail> getIndex() {
        return collectExecutionQueryService.getIndex();
    }

    /**
     * 수집 실행 이력을 단건 조회한다.
     */
    @Override
    @GetMapping("/{executionId}")
    public ResCollectExecutionsGetDetail getDetail(@PathVariable final Long executionId) {
        return collectExecutionQueryService.getDetail(executionId);
    }

    /**
     * 수집 실행에 포함된 ETF item 목록을 조회한다.
     */
    @Override
    @GetMapping("/{executionId}/items")
    public List<ResCollectExecutionsGetPathItems> getPathItems(@PathVariable final Long executionId) {
        return collectExecutionQueryService.getPathItems(executionId);
    }
}
