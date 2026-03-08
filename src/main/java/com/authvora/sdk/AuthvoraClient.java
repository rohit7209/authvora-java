package com.authvora.sdk;

import com.authvora.sdk.model.TokenPair;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

public class AuthvoraClient {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final String baseUrl;
    private final String tenantId;
    private final String apiKey;
    private final HttpClient httpClient;

    private String accessToken;
    private String refreshToken;
    private long tokenExpiresAt;

    public AuthvoraClient(AuthvoraConfig config) {
        this.baseUrl = config.getBaseUrl();
        this.tenantId = config.getTenantId();
        this.apiKey = config.getApiKey();
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public String getBaseUrl() { return baseUrl; }
    public String getTenantId() { return tenantId; }

    public void setTokens(String accessToken, String refreshToken, int expiresIn) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.tokenExpiresAt = System.currentTimeMillis() / 1000 + expiresIn;
    }

    public void clearTokens() {
        this.accessToken = null;
        this.refreshToken = null;
        this.tokenExpiresAt = 0;
    }

    public String getAccessToken() {
        long now = System.currentTimeMillis() / 1000;
        long buffer = 60;

        if (accessToken != null && tokenExpiresAt > now + buffer) {
            return accessToken;
        }

        if (refreshToken != null) {
            try {
                TokenPair pair = refreshTokens();
                return pair.getAccessToken();
            } catch (Exception e) {
                clearTokens();
                return null;
            }
        }

        return accessToken;
    }

    private TokenPair refreshTokens() {
        if (refreshToken == null) {
            throw new AuthvoraException("NO_REFRESH_TOKEN", "No refresh token available", 0);
        }
        TokenPair pair = request("POST", "/auth/refresh",
                Map.of("refresh_token", refreshToken), false, TokenPair.class);
        setTokens(pair.getAccessToken(), pair.getRefreshToken(), pair.getExpiresIn());
        return pair;
    }

    public <T> T request(String method, String path, Object body, boolean authenticated, Class<T> responseType) {
        String url = baseUrl + (path.startsWith("/") ? path : "/" + path);

        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json")
                .header("X-Tenant-ID", tenantId);

        if (apiKey != null && !apiKey.isBlank()) {
            builder.header("X-API-Key", apiKey);
        }

        if (authenticated) {
            String token = getAccessToken();
            if (token == null) {
                throw new AuthvoraException("TOKEN_REQUIRED", "Authentication required", 401);
            }
            builder.header("Authorization", "Bearer " + token);
        }

        if (body != null && ("POST".equals(method) || "PUT".equals(method) || "PATCH".equals(method))) {
            try {
                String json = MAPPER.writeValueAsString(body);
                builder.method(method, HttpRequest.BodyPublishers.ofString(json));
            } catch (Exception e) {
                throw new AuthvoraException("SERIALIZATION_ERROR", "Failed to serialize request body", 0, e);
            }
        } else {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        }

        HttpResponse<String> response;
        try {
            response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            throw new AuthvoraException("NETWORK_ERROR", e.getMessage(), 0, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AuthvoraException("NETWORK_ERROR", "Request interrupted", 0, e);
        }

        if (response.statusCode() >= 400) {
            throw parseErrorResponse(response);
        }

        if (response.statusCode() == 204 || response.body() == null || response.body().isBlank()) {
            return null;
        }

        try {
            return MAPPER.readValue(response.body(), responseType);
        } catch (Exception e) {
            throw new AuthvoraException("INVALID_RESPONSE", "Failed to parse response", response.statusCode(), e);
        }
    }

    /**
     * Raw request returning the response body as a string (for JWKS / generic JSON).
     */
    public String requestRaw(String method, String path, boolean authenticated) {
        String url = baseUrl + (path.startsWith("/") ? path : "/" + path);

        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json")
                .header("X-Tenant-ID", tenantId)
                .method(method, HttpRequest.BodyPublishers.noBody());

        if (authenticated) {
            String token = getAccessToken();
            if (token != null) {
                builder.header("Authorization", "Bearer " + token);
            }
        }

        HttpResponse<String> response;
        try {
            response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            throw new AuthvoraException("NETWORK_ERROR", e.getMessage(), 0, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AuthvoraException("NETWORK_ERROR", "Request interrupted", 0, e);
        }

        if (response.statusCode() >= 400) {
            throw parseErrorResponse(response);
        }

        return response.body();
    }

    private AuthvoraException parseErrorResponse(HttpResponse<String> response) {
        try {
            JsonNode root = MAPPER.readTree(response.body());
            JsonNode error = root.get("error");
            if (error != null) {
                String code = error.has("code") ? error.get("code").asText() : "UNKNOWN_ERROR";
                String message = error.has("message") ? error.get("message").asText() : "Request failed";
                int status = error.has("status") ? error.get("status").asInt() : response.statusCode();
                return new AuthvoraException(code, message, status);
            }
        } catch (Exception ignored) {}
        return new AuthvoraException("UNKNOWN_ERROR", "Request failed with status " + response.statusCode(), response.statusCode());
    }
}
