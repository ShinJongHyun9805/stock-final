package com.tf.stock.handler.api.v1.au.barometer.docs;

import com.tf.stock.handler.api.v1.au.barometer.dto.BarometerPeriod;
import com.tf.stock.handler.api.v1.au.barometer.dto.ResBarometerEtfsGetIndex;
import com.tf.stock.handler.api.v1.au.barometer.dto.ResBarometerEtfsGetPeriodsPath;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

/** ETF 바로미터 API 계약. */
@Tag(name = "ETF 바로미터")
public interface V1AuBarometerEtfsApiDocs {

    @Operation(operationId = "getBarometerEtfsIndex", summary = "가장 최근 거래일 기준 ETF 바로미터 데이터를 조회한다.")
    @ApiResponse(responseCode = "200", description = "요청 성공", useReturnTypeSchema = true)
    ResBarometerEtfsGetIndex getIndex();

    @Operation(operationId = "getBarometerEtfsPeriodsPath", summary = "실시간/일별/주별 ETF 바로미터 데이터를 조회한다.")
    @ApiResponse(responseCode = "200", description = "요청 성공", useReturnTypeSchema = true)
    ResBarometerEtfsGetPeriodsPath getPeriodsPath(BarometerPeriod period);

    @Operation(operationId = "postBarometerEtfsRealtimeCollect", summary = "활성 ETF 전체의 실시간 스냅샷을 수동 수집한다.")
    @ApiResponse(responseCode = "200", description = "요청 성공", useReturnTypeSchema = true)
    ResBarometerEtfsGetPeriodsPath postRealtimeCollect();
}
