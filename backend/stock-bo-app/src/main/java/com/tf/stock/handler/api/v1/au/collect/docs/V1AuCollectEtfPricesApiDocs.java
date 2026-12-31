package com.tf.stock.handler.api.v1.au.collect.docs;

import com.tf.stock.handler.api.v1.au.collect.dto.ResCollectEtfPricesPostIndex;
import com.tf.stock.common.manager.collect.EtfHistoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import org.springframework.http.ResponseEntity;

/** ETF 종가 수집 API 계약. */
@Tag(name = "ETF 종가 수집")
public interface V1AuCollectEtfPricesApiDocs {

    @Operation(operationId = "collectHistory", summary = "SOXX와 SPY를 제외한 활성 ETF의 최근 3년 일봉을 보완한다.")
    EtfHistoryService.Progress collectHistory();

    @Operation(operationId = "historyStatus", summary = "ETF 과거 일봉 수집 진행 상황을 조회한다.")
    EtfHistoryService.Progress historyStatus();

    @Operation(operationId = "postCollectEtfPricesIndex", summary = "ETF 누락 일봉 수집. full=true이면 최근 설정 기간 전체를 재수집한다.")
    @ApiResponse(responseCode = "202", description = "수집 요청 접수", useReturnTypeSchema = true)
    ResponseEntity<ResCollectEtfPricesPostIndex> postIndex(LocalDate toDate, boolean full);
}
