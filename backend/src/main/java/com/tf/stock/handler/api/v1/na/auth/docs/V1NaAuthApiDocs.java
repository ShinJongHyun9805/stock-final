package com.tf.stock.handler.api.v1.na.auth.docs;

import com.tf.stock.common.model.auth.ResAuthUser;
import com.tf.stock.handler.api.v1.na.auth.dto.ReqAuthPostLogin;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;

/** 세션 인증 API 계약. */
@Tag(name = "세션 인증")
public interface V1NaAuthApiDocs {

    @Operation(operationId = "postAuthLogin", summary = "사용자를 인증하고 로그인 세션을 생성한다.")
    @ApiResponse(responseCode = "200", description = "요청 성공", useReturnTypeSchema = true)
    ResAuthUser postLogin(ReqAuthPostLogin request, HttpServletRequest servletRequest);
}
