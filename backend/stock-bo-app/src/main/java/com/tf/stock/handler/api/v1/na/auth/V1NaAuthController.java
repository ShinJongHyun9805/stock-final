package com.tf.stock.handler.api.v1.na.auth;

import com.tf.stock.common.manager.auth.AuthSessionManager;
import com.tf.stock.common.model.auth.ResAuthUser;
import com.tf.stock.handler.api.v1.na.auth.docs.V1NaAuthApiDocs;
import com.tf.stock.handler.api.v1.na.auth.dto.ReqAuthPostLogin;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 세션 인증 요청을 처리한다. */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class V1NaAuthController implements V1NaAuthApiDocs {

    private final AuthSessionManager authSessionManager;

    @Override
    @PostMapping("/login")
    public ResAuthUser postLogin(@Valid @RequestBody final ReqAuthPostLogin request, final HttpServletRequest servletRequest) {
        return authSessionManager.login(request.username(), request.password(), servletRequest);
    }
}
