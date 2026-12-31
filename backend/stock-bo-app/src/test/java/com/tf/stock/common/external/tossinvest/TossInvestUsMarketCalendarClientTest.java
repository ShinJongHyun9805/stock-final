package com.tf.stock.common.external.tossinvest;

import com.tf.stock.common.external.market.UsMarketSession;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class TossInvestUsMarketCalendarClientTest {

    @Test
    void findSessionsParsesUsRegularMarketEndTimes() {
        RestClient.Builder restClientBuilder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restClientBuilder).build();
        TossInvestAccessTokenProvider accessTokenProvider = new TossInvestAccessTokenProvider(
                restClientBuilder,
                "https://openapi.tossinvest.com",
                "client-id",
                "client-secret"
        );
        TossInvestUsMarketCalendarClient adapter = new TossInvestUsMarketCalendarClient(
                restClientBuilder,
                "https://openapi.tossinvest.com",
                accessTokenProvider
        );

        server.expect(requestTo("https://openapi.tossinvest.com/oauth2/token"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentType(MediaType.APPLICATION_FORM_URLENCODED))
                .andRespond(withSuccess("""
                        {
                          "access_token": "access-token",
                          "token_type": "Bearer",
                          "expires_in": 86400
                        }
                        """, MediaType.APPLICATION_JSON));

        server.expect(requestTo("https://openapi.tossinvest.com/api/v1/market-calendar/US?date=2026-07-07"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer access-token"))
                .andRespond(withSuccess("""
                        {
                          "result": {
                            "previousBusinessDay": {
                              "date": "2026-07-06",
                              "regularMarket": {
                                "startTime": "2026-07-06T22:30:00+09:00",
                                "endTime": "2026-07-07T05:00:00+09:00"
                              }
                            },
                            "today": {
                              "date": "2026-07-07",
                              "regularMarket": {
                                "startTime": "2026-07-07T22:30:00+09:00",
                                "endTime": "2026-07-08T05:00:00+09:00"
                              }
                            },
                            "nextBusinessDay": {
                              "date": "2026-07-08",
                              "regularMarket": {
                                "startTime": "2026-07-08T22:30:00+09:00",
                                "endTime": "2026-07-09T05:00:00+09:00"
                              }
                            }
                          }
                        }
                        """, MediaType.APPLICATION_JSON));

        List<UsMarketSession> sessions = adapter.findSessions(LocalDate.of(2026, 7, 7));

        assertThat(sessions).hasSize(3);
        assertThat(sessions.get(0).marketDate()).isEqualTo(LocalDate.of(2026, 7, 6));
        assertThat(sessions.get(0).regularMarketEndAt()).isEqualTo(OffsetDateTime.parse("2026-07-07T05:00:00+09:00"));
        assertThat(sessions.get(1).marketDate()).isEqualTo(LocalDate.of(2026, 7, 7));
        assertThat(sessions.get(1).regularMarketEndAt()).isEqualTo(OffsetDateTime.parse("2026-07-08T05:00:00+09:00"));
        server.verify();
    }
}
