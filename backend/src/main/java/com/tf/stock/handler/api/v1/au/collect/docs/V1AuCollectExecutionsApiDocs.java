package com.tf.stock.handler.api.v1.au.collect.docs;

import com.tf.stock.handler.api.v1.au.collect.dto.ResCollectExecutionsGetDetail;
import com.tf.stock.handler.api.v1.au.collect.dto.ResCollectExecutionsGetPathItems;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;

/** 수집 이력 API 계약. */
@Tag(name = "수집 이력")
public interface V1AuCollectExecutionsApiDocs {

    @Operation(operationId = "getCollectExecutionsIndex", summary = "최근 수집 실행 이력을 조회한다.")
    @ApiResponse(responseCode = "200", description = "요청 성공", useReturnTypeSchema = true)
    List<ResCollectExecutionsGetDetail> getIndex();

    @Operation(operationId = "getCollectExecutionsDetail", summary = "수집 실행 이력을 단건 조회한다.")
    @ApiResponse(responseCode = "200", description = "요청 성공", useReturnTypeSchema = true)
    ResCollectExecutionsGetDetail getDetail(Long executionId);

    @Operation(operationId = "getCollectExecutionsPathItems", summary = "수집 실행에 포함된 ETF item 목록을 조회한다.")
    @ApiResponse(responseCode = "200", description = "요청 성공", useReturnTypeSchema = true)
    List<ResCollectExecutionsGetPathItems> getPathItems(Long executionId);
}
