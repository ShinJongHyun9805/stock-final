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

    @Operation(operationId = "postCollectEtfPricesIndex", summary = "활성 ETF 전체의 일별 가격 수집을 백그라운드로 시작한다.")
    @ApiResponse(responseCode = "202", description = "수집 요청 접수", useReturnTypeSchema = true)
    ResponseEntity<ResCollectEtfPricesPostIndex> postIndex(LocalDate toDate);
}
