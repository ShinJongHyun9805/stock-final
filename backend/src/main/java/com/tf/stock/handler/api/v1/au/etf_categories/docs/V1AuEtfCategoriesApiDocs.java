package com.tf.stock.handler.api.v1.au.etf_categories.docs;

import com.tf.stock.handler.api.v1.au.etf_categories.dto.ReqEtfCategoriesPostIndex;
import com.tf.stock.handler.api.v1.au.etf_categories.dto.ReqEtfCategoriesPutPath;
import com.tf.stock.handler.api.v1.au.etf_categories.dto.ResEtfCategory;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.ResponseEntity;

/** ETF 카테고리 API 계약. */
@Tag(name = "ETF 카테고리")
public interface V1AuEtfCategoriesApiDocs {

    @Operation(operationId = "getEtfCategoriesIndex", summary = "기본값은 활성 카테고리만 조회하고, 관리 화면에서는 includeInactive=true로 전체 카테고리를 조회한다.")
    @ApiResponse(responseCode = "200", description = "요청 성공", useReturnTypeSchema = true)
    List<ResEtfCategory> getIndex(boolean includeInactive);

    @Operation(operationId = "postEtfCategoriesIndex", summary = "신규 ETF 카테고리를 등록한다.")
    @ApiResponse(responseCode = "201", description = "등록 완료", useReturnTypeSchema = true)
    ResponseEntity<ResEtfCategory> postIndex(ReqEtfCategoriesPostIndex request);

    @Operation(operationId = "putEtfCategoriesPath", summary = "ETF 카테고리의 표시 정보, 순서, 활성 상태를 수정한다.")
    @ApiResponse(responseCode = "200", description = "요청 성공", useReturnTypeSchema = true)
    ResEtfCategory putPath(Long id, ReqEtfCategoriesPutPath request);

    @Operation(operationId = "deleteEtfCategoriesPath", summary = "ETF 카테고리를 비활성화한다.")
    @ApiResponse(responseCode = "204", description = "처리 완료")
    ResponseEntity<Void> deletePath(Long id);
}
