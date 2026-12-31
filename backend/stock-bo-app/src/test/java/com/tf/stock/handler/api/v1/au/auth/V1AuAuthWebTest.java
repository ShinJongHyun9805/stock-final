package com.tf.stock.handler.api.v1.au.auth;

import com.tf.stock.common.exception.GlobalExceptionHandler;
import com.tf.stock.common.manager.auth.AuthSessionManager;
import com.tf.stock.dao.data_source_default.AppUserDao;
import com.tf.stock.dao.data_source_default.model.entity.auth.AppUser;
import com.tf.stock.dao.data_source_default.model.entity.auth.UserRole;
import com.tf.stock.handler.api.v1.na.auth.V1NaAuthController;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class V1AuAuthWebTest {

    private MockMvc mockMvc;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private AppUserDao appUserDao;

    @Mock
    private Authentication authentication;

    @BeforeEach
    void setUp() {
        AuthSessionManager sessions = new AuthSessionManager(authenticationManager, appUserDao);
        mockMvc = MockMvcBuilders
                .standaloneSetup(new V1NaAuthController(sessions), new V1AuAuthController(sessions))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("로그인 성공 시 사용자 정보와 보안 세션을 반환한다")
    void login() throws Exception {
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(authentication);
        when(authentication.getName()).thenReturn("admin");
        when(appUserDao.findByUsername("admin"))
                .thenReturn(Optional.of(adminUser()));

        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "admin",
                                  "password": "mock-login-input"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("admin"))
                .andExpect(jsonPath("$.displayName").value("관리자"))
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andReturn();

        Object securityContext = result.getRequest()
                .getSession(false)
                .getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);

        assertInstanceOf(SecurityContext.class, securityContext);
    }

    @Test
    @DisplayName("현재 로그인한 사용자 정보를 조회한다")
    void me() throws Exception {
        when(authentication.getName()).thenReturn("admin");
        when(appUserDao.findByUsername("admin"))
                .thenReturn(Optional.of(adminUser()));

        mockMvc.perform(get("/api/v1/auth/me").principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("admin"))
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }

    private AppUser adminUser() {
        return AppUser.builder()
                .username("admin")
                .password("encoded")
                .displayName("관리자")
                .role(UserRole.ADMIN)
                .build();
    }
}
