package com.tf.stock.common.manager.auth;

import com.tf.stock.common.model.auth.ResAuthUser;
import com.tf.stock.dao.data_source_default.AppUserDao;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthSessionManager {

    private final AuthenticationManager authenticationManager;
    private final AppUserDao appUserDao;

    /** 자격 증명을 검증하고 로그인한 사용자의 보안 컨텍스트를 세션에 저장한다. */
    public ResAuthUser login(final String username, final String password, final HttpServletRequest servletRequest) {
        Authentication authentication = authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(username, password));

        SecurityContext securityContext = SecurityContextHolder.createEmptyContext();
        securityContext.setAuthentication(authentication);
        SecurityContextHolder.setContext(securityContext);
        servletRequest.getSession(true).setAttribute(
                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                securityContext
        );

        return findCurrentUser(authentication);
    }

    /** 현재 인증과 HTTP 세션을 해제한다. */
    public void logout(final HttpServletRequest request) {
        SecurityContextHolder.clearContext();
        var session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
    }

    /** 세션에서 인증한 사용자 정보를 조회한다. */
    public ResAuthUser findCurrentUser(final Authentication authentication) {
        return appUserDao.findByUsername(authentication.getName())
                .map(ResAuthUser::from)
                .orElseThrow(() -> new IllegalStateException("인증된 사용자를 찾을 수 없습니다."));
    }
}
