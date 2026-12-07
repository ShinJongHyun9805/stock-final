package com.tf.stock.handler.api.v1.au.auth.docs;

import com.tf.stock.common.model.auth.ResAuthUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;

/** 세션 인증 API 계약. */
@Tag(name = "세션 인증")
public interface V1AuAuthApiDocs {

    @Operation(operationId = "getAuthMe", summary = "로그인한 사용자의 정보를 조회한다.")
    @ApiResponse(responseCode = "200", description = "요청 성공", useReturnTypeSchema = true)
    ResAuthUser getMe(Authentication authentication);

    @Operation(operationId = "postAuthLogout", summary = "현재 로그인 세션을 종료한다.")
    @ApiResponse(responseCode = "204", description = "처리 완료")
    ResponseEntity<Void> postLogout(HttpServletRequest request);
}
