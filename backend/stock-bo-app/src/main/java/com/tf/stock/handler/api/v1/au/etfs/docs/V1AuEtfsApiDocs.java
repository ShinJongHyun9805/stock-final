package com.tf.stock.handler.api.v1.au.etfs.docs;

import com.tf.stock.handler.api.v1.au.etfs.dto.ReqEtfsPatchPathDisplayInfo;
import com.tf.stock.handler.api.v1.au.etfs.dto.ReqEtfsPatchPathDisplayOrder;
import com.tf.stock.handler.api.v1.au.etfs.dto.ReqEtfsPostIndex;
import com.tf.stock.handler.api.v1.au.etfs.dto.ReqEtfsPutPath;
import com.tf.stock.handler.api.v1.au.etfs.dto.ResEtf;
import com.tf.stock.handler.api.v1.au.etfs.dto.ResEtfsGetIndex;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.ResponseEntity;

/** ETF 관리 API 계약. */
@Tag(name = "ETF 관리")
public interface V1AuEtfsApiDocs {

    @Operation(operationId = "getEtfsIndex", summary = "활성 ETF 목록을 카테고리 정보와 함께 조회한다.")
    @ApiResponse(responseCode = "200", description = "요청 성공", useReturnTypeSchema = true)
    List<ResEtfsGetIndex> getIndex(boolean includeInactive);

    @Operation(operationId = "postEtfsIndex", summary = "신규 ETF 티커를 등록한다.")
    @ApiResponse(responseCode = "201", description = "등록 완료", useReturnTypeSchema = true)
    ResponseEntity<ResEtf> postIndex(ReqEtfsPostIndex request);

    @Operation(operationId = "putEtfsPath", summary = "ETF의 소속 카테고리와 표시/수집 정보를 수정한다.")
    @ApiResponse(responseCode = "200", description = "요청 성공", useReturnTypeSchema = true)
    ResEtf putPath(Long id, ReqEtfsPutPath request);

    @Operation(operationId = "patchEtfsPathDisplayOrder", summary = "ETF의 카테고리 내 정렬 순서만 수정한다.")
    @ApiResponse(responseCode = "200", description = "요청 성공", useReturnTypeSchema = true)
    ResEtf patchPathDisplayOrder(Long id, ReqEtfsPatchPathDisplayOrder request);

    @Operation(operationId = "patchEtfsPathDisplayInfo", summary = "ETF의 화면 표시명과 정렬 순서를 수정한다.")
    @ApiResponse(responseCode = "200", description = "요청 성공", useReturnTypeSchema = true)
    ResEtf patchPathDisplayInfo(Long id, ReqEtfsPatchPathDisplayInfo request);

    @Operation(operationId = "deleteEtfsPath", summary = "ETF를 비활성화한다.")
    @ApiResponse(responseCode = "204", description = "처리 완료")
    ResponseEntity<Void> deletePath(Long id);
}
