package com.tf.stock.common.external.tossinvest;

import com.tf.stock.common.external.etf.EtfClosingPriceLookupException;
import com.tf.stock.common.external.etf.EtfClosingPriceLookupResult;
import com.tf.stock.common.model.chart.DailyCandle;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class TossInvestClosingPriceClientTest {

    @ParameterizedTest
    @ValueSource(ints = {1, 3, 5})
    void aggregatesMinutesByStartTimeAcrossAnInclusivePageBoundary(int minutes) {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        String base = "https://openapi.tossinvest.com";
        var adapter = new TossInvestClosingPriceClient(builder, base,
                new TossInvestAccessTokenProvider(builder, base, "client", "secret"));
        server.expect(requestTo(base + "/oauth2/token")).andRespond(withSuccess(
                "{\"access_token\":\"test\",\"expires_in\":3600}", MediaType.APPLICATION_JSON));
        String at05 = minuteRow("05", 105);
        String at02 = minuteRow("02", 102);
        int count = (6 + 1) * minutes;
        String url = base + "/api/v1/candles?symbol=005930&interval=1m&count=";
        server.expect(requestTo(url + count + "&adjusted=true")).andRespond(withSuccess(
                "{\"result\":{\"candles\":[" + minuteRow("06", 106) + "," + at05 + "," + at02 +
                        "],\"nextBefore\":\"2026-09-10T09:02:00+09:00\"}}", MediaType.APPLICATION_JSON));
        server.expect(requestTo(url + (count - 2) + "&adjusted=true&before=2026-09-10T09%3A02%3A00%2B09%3A00"))
                .andRespond(withSuccess("{\"result\":{\"candles\":[" + at02 + "," + minuteRow("01", 101) + "]}}",
                        MediaType.APPLICATION_JSON));

        var bars = adapter.findMinuteCandles("005930", minutes, 6);
        assertThat(bars).hasSize(minutes == 1 ? 4 : 2);
        var first = bars.getFirst();
        assertThat(first.timestamp()).isEqualTo(Instant.parse("2026-09-10T00:00:00Z"));
        assertThat(first.open()).isEqualByComparingTo("101");
        int lastPrice = switch (minutes) { case 1 -> 101; case 3 -> 102; default -> 105; };
        assertThat(first.close()).isEqualByComparingTo(String.valueOf(lastPrice + 1));
        assertThat(first.high()).isEqualByComparingTo(String.valueOf(lastPrice + 2));
        assertThat(first.low()).isEqualByComparingTo("100");
        assertThat(first.volume()).isEqualByComparingTo(minutes == 1 ? "2.5" : minutes == 3 ? "5" : "7.5");
        assertThat(bars.getLast().coveredUntil()).isEqualTo(Instant.parse("2026-09-10T00:06:00Z"));
        server.verify();
    }

    private String minuteRow(String minute, int price) {
        return """
                {"timestamp":"2026-09-10T09:%s:00+09:00","openPrice":"%d","highPrice":"%d",
                 "lowPrice":"%d","closePrice":"%d","volume":"2.5","currency":"KRW"}
                """.formatted(minute, price, price + 2, price - 1, price + 1);
    }

    @Test
    void findDailyCandlesReturnsCompleteOhlcvBeforeTheCutoffInAscendingOrder() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        String baseUrl = "https://openapi.tossinvest.com";
        TossInvestAccessTokenProvider tokenProvider = new TossInvestAccessTokenProvider(
                builder, baseUrl, "client-id", "client-secret"
        );
        TossInvestClosingPriceClient adapter = new TossInvestClosingPriceClient(builder, baseUrl, tokenProvider);

        server.expect(requestTo(baseUrl + "/oauth2/token"))
                .andRespond(withSuccess("""
                        {"access_token":"access-token", "expires_in":86400}
                        """, MediaType.APPLICATION_JSON));
        server.expect(requestTo(baseUrl + "/api/v1/candles?symbol=AAPL&interval=1d&count=5&adjusted=true"))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer access-token"))
                .andRespond(withSuccess("""
                        {"result":{"candles":[
                          {"timestamp":"2026-07-10T09:30:00-04:00","openPrice":"10","highPrice":"12","lowPrice":"9","closePrice":"11","volume":"100","currency":"USD"},
                          {"timestamp":"2026-07-09T09:30:00-04:00","openPrice":"10.1","highPrice":"12.2","lowPrice":"9.3","closePrice":"11.4","volume":"120","currency":"USD"},
                          {"timestamp":"2026-07-09T09:30:00-04:00","openPrice":"10","highPrice":"12","lowPrice":"9","closePrice":"11","volume":"100","currency":"USD"},
                          {"timestamp":"2026-07-08T09:30:00-04:00","closePrice":"11","volume":"100","currency":"USD"},
                          {"timestamp":"2026-07-07T09:30:00-04:00","openPrice":"9","highPrice":"10","lowPrice":"8","closePrice":"9","volume":"90","currency":"USD"}
                        ]}}
                        """, MediaType.APPLICATION_JSON));

        List<DailyCandle> result = adapter.findDailyCandles("AAPL", LocalDate.of(2026, 7, 9), 4);

        assertThat(result).extracting(DailyCandle::tradeDate)
                .containsExactly(LocalDate.of(2026, 7, 7), LocalDate.of(2026, 7, 9));
        assertThat(result.get(1)).isEqualTo(new DailyCandle(
                LocalDate.of(2026, 7, 9), new BigDecimal("10.1"), new BigDecimal("12.2"),
                new BigDecimal("9.3"), new BigDecimal("11.4"), 120L, "USD"
        ));
        server.verify();
    }

    @Test
    void findLatestClosingPriceFetchesDailyCandle() {
        RestClient.Builder restClientBuilder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restClientBuilder).build();
        TossInvestAccessTokenProvider accessTokenProvider = new TossInvestAccessTokenProvider(
                restClientBuilder,
                "https://openapi.tossinvest.com",
                "client-id",
                "client-secret"
        );
        TossInvestClosingPriceClient adapter = new TossInvestClosingPriceClient(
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

        server.expect(requestTo("https://openapi.tossinvest.com/api/v1/candles?symbol=ARKK&interval=1d&count=5&adjusted=true"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer access-token"))
                .andRespond(withSuccess("""
                        {
                          "result": {
                            "candles": [
                              {
                                "timestamp": "2026-07-06T09:00:00-04:00",
                                "openPrice": "73.10",
                                "highPrice": "75.20",
                                "lowPrice": "72.80",
                                "closePrice": "74.55",
                                "volume": "1234567",
                                "currency": "USD"
                              }
                            ]
                          }
                        }
                        """, MediaType.APPLICATION_JSON));

        Optional<EtfClosingPriceLookupResult> result = adapter.findLatestClosingPrice("TOSSINVEST", "arkk");

        assertThat(result).isPresent();
        assertThat(result.get().providerSymbol()).isEqualTo("ARKK");
        assertThat(result.get().tradeDate()).isEqualTo(LocalDate.of(2026, 7, 6));
        assertThat(result.get().openPrice()).isEqualByComparingTo("73.10");
        assertThat(result.get().highPrice()).isEqualByComparingTo("75.20");
        assertThat(result.get().lowPrice()).isEqualByComparingTo("72.80");
        assertThat(result.get().closePrice()).isEqualByComparingTo(new BigDecimal("74.55"));
        assertThat(result.get().volume()).isEqualTo(1234567L);
        assertThat(result.get().currency()).isEqualTo("USD");
        server.verify();
    }

    @Test
    void findClosingPriceSelectsTargetTradeDateCandle() {
        RestClient.Builder restClientBuilder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restClientBuilder).build();
        TossInvestAccessTokenProvider accessTokenProvider = new TossInvestAccessTokenProvider(
                restClientBuilder,
                "https://openapi.tossinvest.com",
                "client-id",
                "client-secret"
        );
        TossInvestClosingPriceClient adapter = new TossInvestClosingPriceClient(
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

        server.expect(requestTo("https://openapi.tossinvest.com/api/v1/candles?symbol=ARKK&interval=1d&count=5&adjusted=true&before=2026-07-07T03%3A59%3A59Z"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer access-token"))
                .andRespond(withSuccess("""
                        {
                          "result": {
                            "candles": [
                              {
                                "timestamp": "2026-07-07T09:00:00-04:00",
                                "closePrice": "76.10",
                                "volume": "2000000",
                                "currency": "USD"
                              },
                              {
                                "timestamp": "2026-07-06T09:00:00-04:00",
                                "closePrice": "74.55",
                                "volume": "1234567",
                                "currency": "USD"
                              }
                            ]
                          }
                        }
                        """, MediaType.APPLICATION_JSON));

        Optional<EtfClosingPriceLookupResult> result = adapter.findClosingPrice(
                "TOSSINVEST",
                "ARKK",
                LocalDate.of(2026, 7, 6)
        );

        assertThat(result).isPresent();
        assertThat(result.get().tradeDate()).isEqualTo(LocalDate.of(2026, 7, 6));
        assertThat(result.get().closePrice()).isEqualByComparingTo(new BigDecimal("74.55"));
        assertThat(result.get().volume()).isEqualTo(1234567L);
        server.verify();
    }

    @Test
    void findRecentDailyClosingPricesReturnsCandlesUpToToDateInAscendingOrder() {
        RestClient.Builder restClientBuilder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restClientBuilder).build();
        TossInvestAccessTokenProvider accessTokenProvider = new TossInvestAccessTokenProvider(
                restClientBuilder,
                "https://openapi.tossinvest.com",
                "client-id",
                "client-secret"
        );
        TossInvestClosingPriceClient adapter = new TossInvestClosingPriceClient(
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

        server.expect(requestTo("https://openapi.tossinvest.com/api/v1/candles?symbol=ARKK&interval=1d&count=10&adjusted=true&before=2026-07-08T03%3A59%3A59Z"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer access-token"))
                .andRespond(withSuccess("""
                        {
                          "result": {
                            "candles": [
                              {
                                "timestamp": "2026-07-08T09:00:00-04:00",
                                "closePrice": "77.10",
                                "volume": "3000000",
                                "currency": "USD"
                              },
                              {
                                "timestamp": "2026-07-07T09:00:00-04:00",
                                "closePrice": "76.10",
                                "volume": "2000000",
                                "currency": "USD"
                              },
                              {
                                "timestamp": "2026-07-06T09:00:00-04:00",
                                "closePrice": "74.55",
                                "volume": "1234567",
                                "currency": "USD"
                              }
                            ]
                          }
                        }
                        """, MediaType.APPLICATION_JSON));

        List<EtfClosingPriceLookupResult> results = adapter.findRecentDailyClosingPrices(
                "TOSSINVEST",
                "ARKK",
                LocalDate.of(2026, 7, 7),
                10
        );

        assertThat(results).hasSize(2);
        assertThat(results).extracting(EtfClosingPriceLookupResult::tradeDate)
                .containsExactly(LocalDate.of(2026, 7, 6), LocalDate.of(2026, 7, 7));
        assertThat(results.get(0).closePrice()).isEqualByComparingTo(new BigDecimal("74.55"));
        assertThat(results.get(1).closePrice()).isEqualByComparingTo(new BigDecimal("76.10"));
        server.verify();
    }

    @Test
    void findRecentDailyClosingPricesThrowsDetailedMessageWhenTossReturnsHttpError() {
        RestClient.Builder restClientBuilder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restClientBuilder).build();
        TossInvestAccessTokenProvider accessTokenProvider = new TossInvestAccessTokenProvider(
                restClientBuilder,
                "https://openapi.tossinvest.com",
                "client-id",
                "client-secret"
        );
        TossInvestClosingPriceClient adapter = new TossInvestClosingPriceClient(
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

        server.expect(requestTo("https://openapi.tossinvest.com/api/v1/candles?symbol=XLI&interval=1d&count=5&adjusted=true&before=2026-07-08T03%3A59%3A59Z"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer access-token"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("""
                                {"message":"symbol not found"}
                                """));

        assertThatThrownBy(() -> adapter.findRecentDailyClosingPrices(
                "TOSSINVEST",
                "XLI",
                LocalDate.of(2026, 7, 7),
                5
        ))
                .isInstanceOf(EtfClosingPriceLookupException.class)
                .hasMessageContaining("Toss candles API failed")
                .hasMessageContaining("symbol=XLI")
                .hasMessageContaining("status=404")
                .hasMessageContaining("symbol not found");
        server.verify();
    }

    @Test
    void findRecentDailyClosingPricesThrowsDetailedMessageWhenCandlesAreEmpty() {
        RestClient.Builder restClientBuilder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restClientBuilder).build();
        TossInvestAccessTokenProvider accessTokenProvider = new TossInvestAccessTokenProvider(
                restClientBuilder,
                "https://openapi.tossinvest.com",
                "client-id",
                "client-secret"
        );
        TossInvestClosingPriceClient adapter = new TossInvestClosingPriceClient(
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

        server.expect(requestTo("https://openapi.tossinvest.com/api/v1/candles?symbol=XLI&interval=1d&count=5&adjusted=true&before=2026-07-08T03%3A59%3A59Z"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer access-token"))
                .andRespond(withSuccess("""
                        {
                          "result": {
                            "candles": []
                          }
                        }
                        """, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> adapter.findRecentDailyClosingPrices(
                "TOSSINVEST",
                "XLI",
                LocalDate.of(2026, 7, 7),
                5
        ))
                .isInstanceOf(EtfClosingPriceLookupException.class)
                .hasMessageContaining("Toss candles response has no candles")
                .hasMessageContaining("symbol=XLI");
        server.verify();
    }
}
