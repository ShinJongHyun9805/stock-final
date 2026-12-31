package com.tf.stock.common.external.tossinvest;

import java.net.URI;
import java.time.Duration;
import java.time.LocalDateTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class TossInvestAccessTokenProvider {

    private static final Duration TOKEN_REFRESH_SKEW = Duration.ofSeconds(60);

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String baseUrl;
    private final String clientId;
    private final String clientSecret;

    private String accessToken;
    private LocalDateTime accessTokenExpiresAt;

    public TossInvestAccessTokenProvider(
            RestClient.Builder restClientBuilder,
            @Value("${stock.toss-invest.base-url}") String baseUrl,
            @Value("${stock.toss-invest.client-id:}") String clientId,
            @Value("${stock.toss-invest.client-secret:}") String clientSecret
    ) {
        this.restClient = restClientBuilder
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .build();
        this.objectMapper = new ObjectMapper();
        this.baseUrl = removeTrailingSlash(baseUrl);
        this.clientId = clientId == null ? "" : clientId.trim();
        this.clientSecret = clientSecret == null ? "" : clientSecret.trim();
    }

    public boolean isConfigured() {
        return !clientId.isBlank() && !clientSecret.isBlank();
    }

    public synchronized String getValidAccessToken() {
        if (accessToken != null && accessTokenExpiresAt != null
                && LocalDateTime.now().plus(TOKEN_REFRESH_SKEW).isBefore(accessTokenExpiresAt)) {
            return accessToken;
        }

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);

        String responseBody = restClient.post()
                .uri(URI.create(baseUrl + "/oauth2/token"))
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(String.class);

        try {
            JsonNode response = objectMapper.readTree(responseBody);
            String token = response.path("access_token").asString();
            long expiresIn = response.path("expires_in").asLong(0);
            if (token == null || token.isBlank() || expiresIn <= 0) {
                throw new IllegalStateException("Toss Invest token response is invalid");
            }
            this.accessToken = token;
            this.accessTokenExpiresAt = LocalDateTime.now().plusSeconds(expiresIn);
            return token;
        } catch (Exception exception) {
            throw new IllegalStateException("Toss Invest token response parse failed", exception);
        }
    }

    private String removeTrailingSlash(String value) {
        if (value == null || value.isBlank()) {
            return "https://openapi.tossinvest.com";
        }
        return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }
}
