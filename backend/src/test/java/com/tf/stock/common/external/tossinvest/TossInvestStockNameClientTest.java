package com.tf.stock.common.external.tossinvest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class TossInvestStockNameClientTest {

    private static final String BASE_URL = "https://openapi.tossinvest.com";

    private MockRestServiceServer server;
    private TossInvestStockNameClient adapter;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        var tokenProvider = new TossInvestAccessTokenProvider(builder, BASE_URL, "client-id", "client-secret");
        adapter = new TossInvestStockNameClient(builder, BASE_URL, tokenProvider);
        server.expect(requestTo(BASE_URL + "/oauth2/token"))
                .andRespond(withSuccess("""
                        {"access_token":"access-token","expires_in":86400}
                        """, MediaType.APPLICATION_JSON));
    }

    @Test
    void returnsLocalNameForKoreanStockAndEnglishNameForUsStock() {
        server.expect(requestTo(BASE_URL + "/api/v1/stocks?symbols=005930"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer access-token"))
                .andRespond(withSuccess("""
                        {"result":[{"symbol":"005930","name":"삼성전자","englishName":"SamsungElec","market":"KOSPI"}]}
                        """, MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE_URL + "/api/v1/stocks?symbols=TSLA"))
                .andRespond(withSuccess("""
                        {"result":[{"symbol":"TSLA","name":"테슬라","englishName":"Tesla","market":"NASDAQ"}]}
                        """, MediaType.APPLICATION_JSON));

        assertThat(adapter.findName("005930")).contains("삼성전자");
        assertThat(adapter.findName("TSLA")).contains("Tesla");
        server.verify();
    }

    @Test
    void usesAvailableNameAndIgnoresMissingOrFailedLookups() {
        server.expect(requestTo(BASE_URL + "/api/v1/stocks?symbols=SPY"))
                .andRespond(withSuccess("""
                        {"result":[{"symbol":"SPY","name":"SPDR S&P 500 ETF","market":"AMEX"}]}
                        """, MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE_URL + "/api/v1/stocks?symbols=UNKNOWN"))
                .andRespond(withSuccess("""
                        {"result":[]}
                        """, MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE_URL + "/api/v1/stocks?symbols=AAPL"))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));
        server.expect(requestTo(BASE_URL + "/api/v1/stocks?symbols=MSFT"))
                .andRespond(withSuccess("{", MediaType.APPLICATION_JSON));

        assertThat(adapter.findName("SPY")).contains("SPDR S&P 500 ETF");
        assertThat(adapter.findName("UNKNOWN")).isEmpty();
        assertThat(adapter.findName("AAPL")).isEmpty();
        assertThat(adapter.findName("MSFT")).isEmpty();
        server.verify();
    }
}
