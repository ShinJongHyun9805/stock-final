package com.tf.stock.handler.api.v1.au.collect.docs;

import com.tf.stock.handler.api.v1.au.collect.dto.ResCollectEtfPricesPostIndex;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import org.springframework.http.ResponseEntity;

/** ETF 종가 수집 API 계약. */
@Tag(name = "ETF 종가 수집")
public interface V1AuCollectEtfPricesApiDocs {

    @Operation(operationId = "postCollectEtfPricesIndex", summary = "ETF 누락 일봉 수집. full=true이면 최근 설정 기간 전체를 재수집한다.")
    @ApiResponse(responseCode = "202", description = "수집 요청 접수", useReturnTypeSchema = true)
    ResponseEntity<ResCollectEtfPricesPostIndex> postIndex(LocalDate toDate, boolean full);
}
