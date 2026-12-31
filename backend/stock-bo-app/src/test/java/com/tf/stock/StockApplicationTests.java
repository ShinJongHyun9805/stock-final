package com.tf.stock;

import com.tf.stock.common.external.etf.EtfClosingPriceLookupResult;
import com.tf.stock.common.manager.collect.EtfPriceSaveService;
import com.tf.stock.dao.data_source_default.EtfPriceDao;
import com.tf.stock.dao.data_source_default.model.entity.etf.EtfPrice;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import com.tf.stock.dao.data_source_default.AppUserDao;
import com.tf.stock.dao.data_source_default.EtfDao;
import com.tf.stock.dao.data_source_default.model.entity.etf.Etf;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
    void watchHistoryRequiresAdminAndSingleTicker() throws Exception {
        String path = "/api/v1/au/batch/watch-daily/history";
        mvc.perform(post(path)).andExpect(status().isUnauthorized());
        mvc.perform(post(path).with(user("viewer").roles("USER"))).andExpect(status().isForbidden());
        for (String body : List.of("{}", "{\"ticker\":\" \"}", "{\"ticker\":\"AMD,NVDA\"}", "{\"ticker\":\"*\"}")) {
            mvc.perform(post(path).with(user("admin").roles("ADMIN"))
                    .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isBadRequest());
        }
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

    @Test
    @Transactional
    void returnsRegisteredStocksInDisplayOrder(@Autowired EtfDao etfs, @Autowired JdbcTemplate db) throws Exception {
        Long id = etfs.save(Etf.builder().categoryId(1L).ticker("ARKK").name("ARK Innovation")
                .provider("TEST").displayOrder(1).build()).getId();
        db.update("insert into stock_ticker(symbol, name, market) values ('TSLA', '테슬라', 'US'), ('AMD', 'AMD', 'US')");
        String path = "/api/v1/barometer/etfs/" + id + "/stocks";
        mvc.perform(get(path).with(user("viewer"))).andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
        db.update("""
                insert into etf_stock(etf_stock_id, etf_id, stock_symbol, display_order, weight, as_of_date)
                values (1, ?, 'AMD', 2, null, DATE '2026-12-14'), (2, ?, 'TSLA', 1, 9.42, DATE '2026-12-14')
                """, id, id);
        mvc.perform(get(path).with(user("viewer"))).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].symbol").value("TSLA"))
                .andExpect(jsonPath("$[0].name").value("테슬라"))
                .andExpect(jsonPath("$[0].asOfDate").value("2026-12-14"))
                .andExpect(jsonPath("$[0].weight").value(9.42))
                .andExpect(jsonPath("$[1].weight").isEmpty());
    }

    @Test
    @Transactional
    void repairedDailyCandleDisappearsFromMissingDates(
            @Autowired EtfDao etfs, @Autowired EtfPriceDao prices, @Autowired EtfPriceSaveService service
    ) {
        var etf = etfs.save(Etf.builder().categoryId(1L).ticker("TEST").name("Test")
                .provider("TEST").displayOrder(1).build());
        var date = LocalDate.of(2026, 12, 15);
        var close = BigDecimal.TEN;
        prices.save(EtfPrice.builder().etfId(etf.getId()).tradeDate(date).closePrice(close).volume(42L).build());
        assertThat(prices.findIncompleteDates(date.minusDays(2), date.minusDays(1))).isEmpty();
        assertThat(prices.findIncompleteDates(date, date)).containsExactly(new EtfPriceDao.StoredDate(etf.getId(), date, null));
        assertThat(prices.findIncompleteDates(date.plusDays(1), date.plusDays(2))).isEmpty();
        var bar = new EtfClosingPriceLookupResult("TEST", date, close, close, close, close, 45L, "USD");
        assertThat(service.saveMissing(etf, List.of(bar), List.of(date), 0, 0).updatedCount()).isOne();
        assertThat(prices.findIncompleteDates(date, date)).isEmpty();
        assertThat(prices.findAllByTradeDate(date)).singleElement().satisfies(row -> {
            assertThat(row.getVolume()).isEqualTo(42L);
            assertThat(row.getOpenPrice()).isEqualByComparingTo(close);
        });
    }

    @Test
    void batchJobIsAdminOnlyAndAcceptsOnlyYn(@Autowired JdbcTemplate db) throws Exception {
        db.execute("""
                create table batch_job (job_code varchar(50) primary key, job_name varchar(100),
                  cron_expression varchar(100), timezone varchar(64), use_yn varchar(1), updated_at timestamp)
                """);
        try {
            db.update("insert into batch_job values ('WATCH_DAILY_COLLECTION','대표주','0 5 13,16 * * MON-FRI','America/New_York','N',now())");
            String path = "/api/v1/batch-jobs/WATCH_DAILY_COLLECTION";
            var admin = user("manager").roles("ADMIN");
            mvc.perform(get(path)).andExpect(status().isUnauthorized());
            mvc.perform(get(path).with(user("viewer"))).andExpect(status().isForbidden());
            mvc.perform(patch(path + "/use-yn").with(user("viewer")).contentType(MediaType.APPLICATION_JSON)
                    .content("{\"useYn\":\"Y\"}")).andExpect(status().isForbidden());
            mvc.perform(get(path).with(admin)).andExpect(status().isOk()).andExpect(jsonPath("$.useYn").value("N"));
            for (var flag : List.of("Y", "Y", "N")) {
                mvc.perform(patch(path + "/use-yn").with(admin).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"useYn\":\"" + flag + "\"}")).andExpect(status().isOk())
                        .andExpect(jsonPath("$.useYn").value(flag));
            }
            mvc.perform(patch(path + "/use-yn").with(admin).contentType(MediaType.APPLICATION_JSON)
                    .content("{\"useYn\":\"yes\"}")).andExpect(status().isBadRequest());
            mvc.perform(get("/api/v1/batch-jobs/UNKNOWN").with(admin)).andExpect(status().isNotFound());
            mvc.perform(get(path).with(admin)).andExpect(jsonPath("$.useYn").value("N"));
        } finally {
            db.execute("drop table batch_job");
        }
    }
}
