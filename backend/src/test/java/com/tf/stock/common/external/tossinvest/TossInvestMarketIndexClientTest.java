package com.tf.stock.common.external.tossinvest;

import com.tf.stock.common.external.market.MarketIndexLookupResult;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class TossInvestMarketIndexClientTest {

    @Test
    void findLatestIndexUsesMarketIndicatorsForKospi() {
        RestClient.Builder restClientBuilder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restClientBuilder).build();
        TossInvestAccessTokenProvider accessTokenProvider = new TossInvestAccessTokenProvider(
                restClientBuilder,
                "https://openapi.tossinvest.com",
                "client-id",
                "client-secret"
        );
        TossInvestMarketIndexClient adapter = new TossInvestMarketIndexClient(
                restClientBuilder,
                accessTokenProvider,
                "https://openapi.tossinvest.com",
                "https://wts-info-api.tossinvest.com"
        );

        server.expect(requestTo("https://openapi.tossinvest.com/oauth2/token"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("""
                        {
                          "access_token": "access-token",
                          "token_type": "Bearer",
                          "expires_in": 86400
                        }
                        """, MediaType.APPLICATION_JSON));

        server.expect(requestTo("https://openapi.tossinvest.com/api/v1/market-indicators/prices?symbols=KOSPI"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {
                          "result": [
                            {
                              "symbol": "KOSPI",
                              "timestamp": "2026-06-11T15:30:00+09:00",
                              "lastPrice": "2812.45"
                            }
                          ]
                        }
                        """, MediaType.APPLICATION_JSON));

        Optional<MarketIndexLookupResult> result = adapter.findLatestIndex("TOSSINVEST", "KOSPI");

        assertThat(result).isPresent();
        assertThat(result.get().providerSymbol()).isEqualTo("KOSPI");
        assertThat(result.get().tradeDate()).isEqualTo(LocalDate.of(2026, 6, 11));
        assertThat(result.get().value()).isEqualByComparingTo(new BigDecimal("2812.45"));
        server.verify();
    }

    @Test
    void findLatestIndexUsesWtsStockPricesForGlobalIndexSymbols() {
        RestClient.Builder restClientBuilder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restClientBuilder).build();
        TossInvestAccessTokenProvider accessTokenProvider = new TossInvestAccessTokenProvider(
                restClientBuilder,
                "https://openapi.tossinvest.com",
                "client-id",
                "client-secret"
        );
        TossInvestMarketIndexClient adapter = new TossInvestMarketIndexClient(
                restClientBuilder,
                accessTokenProvider,
                "https://openapi.tossinvest.com",
                "https://wts-info-api.tossinvest.com"
        );

        server.expect(requestTo("https://wts-info-api.tossinvest.com/api/v3/stock-prices?productCodes=COMP.NAI"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {
                          "result": [
                            {
                              "productCode": "COMP.NAI",
                              "currency": "USD",
                              "base": 25832.67,
                              "close": 26121.16,
                              "tradingEnd": "2026-07-06T20:00:00Z"
                            }
                          ]
                        }
                        """, MediaType.APPLICATION_JSON));

        Optional<MarketIndexLookupResult> result = adapter.findLatestIndex("TOSSINVEST", "COMP.NAI");

        assertThat(result).isPresent();
        assertThat(result.get().providerSymbol()).isEqualTo("COMP.NAI");
        assertThat(result.get().tradeDate()).isEqualTo(LocalDate.of(2026, 7, 6));
        assertThat(result.get().value()).isEqualByComparingTo(new BigDecimal("26121.16"));
        assertThat(result.get().change()).isEqualByComparingTo(new BigDecimal("288.49"));
        assertThat(result.get().changeRate()).isEqualByComparingTo(new BigDecimal("1.11676415949261100"));
        server.verify();
    }
}
