package com.tf.stock.handler.api.v1.au.menus.docs;

import com.tf.stock.handler.api.v1.au.menus.dto.ReqMenusPostIndex;
import com.tf.stock.handler.api.v1.au.menus.dto.ReqMenusPutPath;
import com.tf.stock.handler.api.v1.au.menus.dto.ResMenu;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.ResponseEntity;

/** 메뉴 API 계약. */
@Tag(name = "메뉴")
public interface V1AuMenusApiDocs {

    @Operation(operationId = "getMenusIndex", summary = "화면 내비게이션 구성에 사용할 활성 메뉴 목록을 조회한다.")
    @ApiResponse(responseCode = "200", description = "요청 성공", useReturnTypeSchema = true)
    List<ResMenu> getIndex();

    @Operation(operationId = "postMenusIndex", summary = "신규 메뉴를 등록한다.")
    @ApiResponse(responseCode = "201", description = "등록 완료", useReturnTypeSchema = true)
    ResponseEntity<ResMenu> postIndex(ReqMenusPostIndex request);

    @Operation(operationId = "putMenusPath", summary = "메뉴의 표시 정보와 이동 경로를 수정한다.")
    @ApiResponse(responseCode = "200", description = "요청 성공", useReturnTypeSchema = true)
    ResMenu putPath(Long id, ReqMenusPutPath request);

    @Operation(operationId = "deleteMenusPath", summary = "메뉴를 비활성화하여 화면 노출 대상에서 제외한다.")
    @ApiResponse(responseCode = "204", description = "처리 완료")
    ResponseEntity<Void> deletePath(Long id);
}
