package com.tf.stock;

import com.tf.stock.dao.data_source_default.AppUserDao;
import com.tf.stock.dao.data_source_default.model.entity.auth.AppUser;
import com.tf.stock.dao.data_source_default.model.entity.auth.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@SpringBootTest
class StockApplicationTests {

    private MockMvc mvc;

    @BeforeEach
    void setUp(@Autowired WebApplicationContext context) {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void publicLoginAndAuthenticatedEndpointsShareTheSession(
            @Autowired AppUserDao users, @Autowired PasswordEncoder encoder
    ) throws Exception {
        users.save(AppUser.builder().username("session-test").password(encoder.encode("test-only"))
                .displayName("세션 테스트").role(UserRole.USER).build());

        mvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized());
        var login = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"session-test","password":"test-only"}
                                """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.username").value("session-test")).andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);

        mvc.perform(get("/api/v1/auth/me").session(session))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("USER"));
        mvc.perform(get("/api/v1/etfs").session(session)).andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/auth/logout").session(session)).andExpect(status().isNoContent());
        assertThat(session.isInvalid()).isTrue();
    }

    @Test
    void deactivatedCategoryOnlyAppearsWhenInactiveCategoriesAreRequested() throws Exception {
        var admin = user("category-test").roles("ADMIN");
        String path = "/api/v1/etf-categories";
        var created = mvc.perform(post(path).with(admin).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code":"CACHE_TEST","name":"테스트","itemLabel":"ETF","displayOrder":1}
                                """))
                .andExpect(status().isCreated()).andReturn();
        mvc.perform(get(path).with(admin)).andExpect(jsonPath("$[*].code", hasItem("CACHE_TEST")));
        mvc.perform(delete(created.getResponse().getHeader("Location")).with(admin)).andExpect(status().isNoContent());

        mvc.perform(get(path).with(admin)).andExpect(jsonPath("$[*].code", not(hasItem("CACHE_TEST"))));
        mvc.perform(get(path).param("includeInactive", "true").with(admin))
                .andExpect(jsonPath("$[*].code", hasItem("CACHE_TEST")));
    }
}
