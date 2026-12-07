package com.tf.stock.handler.api.v1.au.auth;

import com.tf.stock.common.manager.auth.AuthSessionManager;
import com.tf.stock.common.model.auth.ResAuthUser;
import com.tf.stock.handler.api.v1.au.auth.docs.V1AuAuthApiDocs;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 세션 인증 요청을 처리한다. */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class V1AuAuthController implements V1AuAuthApiDocs {

    private final AuthSessionManager authSessionManager;

    @Override
    @GetMapping("/me")
    public ResAuthUser getMe(final Authentication authentication) {
        return authSessionManager.findCurrentUser(authentication);
    }

    @Override
    @PostMapping("/logout")
    public ResponseEntity<Void> postLogout(final HttpServletRequest request) {
        authSessionManager.logout(request);
        return ResponseEntity.noContent().build();
    }
}
