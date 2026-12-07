package com.tf.stock.common.external.tossinvest;

import com.tf.stock.common.external.etf.EtfRealtimeQuoteLookupResponse;
import java.math.BigDecimal;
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

class TossInvestRealtimeQuoteClientTest {

    @Test
    void findLatestQuotesFetchesAccessTokenAndBulkPrices() {
        RestClient.Builder restClientBuilder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restClientBuilder).build();
        TossInvestAccessTokenProvider accessTokenProvider = new TossInvestAccessTokenProvider(
                restClientBuilder,
                "https://openapi.tossinvest.com",
                "client-id",
                "client-secret"
        );
        TossInvestRealtimeQuoteClient adapter = new TossInvestRealtimeQuoteClient(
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

        server.expect(requestTo("https://openapi.tossinvest.com/api/v1/prices?symbols=005930,AAPL"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer access-token"))
                .andRespond(withSuccess("""
                        {
                          "result": [
                            {
                              "symbol": "005930",
                              "timestamp": "2026-03-25T09:30:00.123+09:00",
                              "lastPrice": "72000",
                              "currency": "KRW"
                            },
                            {
                              "symbol": "AAPL",
                              "timestamp": "2026-03-25T09:30:00.123-04:00",
                              "lastPrice": "185.50",
                              "currency": "USD"
                            }
                          ]
                        }
                        """, MediaType.APPLICATION_JSON));

        EtfRealtimeQuoteLookupResponse response = adapter.findLatestQuotes(
                "TOSSINVEST",
                List.of("005930", "aapl")
        );

        assertThat(response.failures()).isEmpty();
        assertThat(response.results()).containsOnlyKeys("005930", "AAPL");
        assertThat(response.results().get("005930").price()).isEqualByComparingTo(new BigDecimal("72000"));
        assertThat(response.results().get("AAPL").price()).isEqualByComparingTo(new BigDecimal("185.50"));
        server.verify();
    }

    @Test
    void findLatestQuotesReturnsFailuresWhenCredentialsAreMissing() {
        TossInvestAccessTokenProvider accessTokenProvider = new TossInvestAccessTokenProvider(
                RestClient.builder(),
                "https://openapi.tossinvest.com",
                "",
                ""
        );
        TossInvestRealtimeQuoteClient adapter = new TossInvestRealtimeQuoteClient(
                RestClient.builder(),
                "https://openapi.tossinvest.com",
                accessTokenProvider
        );

        EtfRealtimeQuoteLookupResponse response = adapter.findLatestQuotes(
                "TOSS",
                List.of("005930", "AAPL")
        );

        assertThat(response.results()).isEmpty();
        assertThat(response.failures()).containsEntry("005930", "Toss Invest API credentials are not configured");
        assertThat(response.failures()).containsEntry("AAPL", "Toss Invest API credentials are not configured");
    }
}
