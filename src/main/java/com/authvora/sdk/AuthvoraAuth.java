package com.authvora.sdk;

import com.authvora.sdk.model.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.Map;

public class AuthvoraAuth {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private final AuthvoraClient client;

    public AuthvoraAuth(AuthvoraClient client) {
        this.client = client;
    }

    public AuthResponse register(String email, String password, String name) {
        Map<String, String> body = name != null
                ? Map.of("email", email, "password", password, "name", name)
                : Map.of("email", email, "password", password);

        AuthResponse response = client.request("POST", "/auth/register", body, false, AuthResponse.class);
        client.setTokens(response.getAccessToken(), response.getRefreshToken(), response.getExpiresIn());
        return response;
    }

    public AuthResponse register(String email, String password) {
        return register(email, password, null);
    }

    public LoginResult login(String email, String password) {
        String raw = client.requestRaw("POST", "/auth/login", false);

        // We need to do the request manually to inspect the JSON before deserializing
        Map<String, String> body = Map.of("email", email, "password", password);
        String responseBody = doLoginRequest(body);

        try {
            JsonNode root = MAPPER.readTree(responseBody);

            if (root.has("mfa_required") && root.get("mfa_required").asBoolean()) {
                MFARequiredResponse mfa = MAPPER.treeToValue(root, MFARequiredResponse.class);
                return LoginResult.mfaRequired(mfa);
            }

            AuthResponse auth = MAPPER.treeToValue(root, AuthResponse.class);
            client.setTokens(auth.getAccessToken(), auth.getRefreshToken(), auth.getExpiresIn());
            return LoginResult.authenticated(auth);
        } catch (AuthvoraException e) {
            throw e;
        } catch (Exception e) {
            throw new AuthvoraException("INVALID_RESPONSE", "Failed to parse login response", 0, e);
        }
    }

    private String doLoginRequest(Map<String, String> body) {
        try {
            String json = MAPPER.writeValueAsString(body);
            java.net.http.HttpRequest request = java.net.http.HttpRequest.newBuilder()
                    .uri(java.net.URI.create(client.getBaseUrl() + "/auth/login"))
                    .timeout(java.time.Duration.ofSeconds(30))
                    .header("Content-Type", "application/json")
                    .header("X-Tenant-ID", client.getTenantId())
                    .POST(java.net.http.HttpRequest.BodyPublishers.ofString(json))
                    .build();

            java.net.http.HttpClient httpClient = java.net.http.HttpClient.newBuilder()
                    .connectTimeout(java.time.Duration.ofSeconds(10))
                    .build();

            java.net.http.HttpResponse<String> response = httpClient.send(request,
                    java.net.http.HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() >= 400) {
                JsonNode root = MAPPER.readTree(response.body());
                JsonNode error = root.get("error");
                if (error != null) {
                    throw new AuthvoraException(
                            error.has("code") ? error.get("code").asText() : "UNKNOWN_ERROR",
                            error.has("message") ? error.get("message").asText() : "Login failed",
                            error.has("status") ? error.get("status").asInt() : response.statusCode()
                    );
                }
                throw new AuthvoraException("UNKNOWN_ERROR", "Login failed", response.statusCode());
            }

            return response.body();
        } catch (AuthvoraException e) {
            throw e;
        } catch (Exception e) {
            throw new AuthvoraException("NETWORK_ERROR", e.getMessage(), 0, e);
        }
    }

    public AuthResponse loginWithGoogle(String code, String redirectUri) {
        Map<String, String> body = Map.of("code", code, "redirect_uri", redirectUri);
        AuthResponse response = client.request("POST", "/auth/google", body, false, AuthResponse.class);
        client.setTokens(response.getAccessToken(), response.getRefreshToken(), response.getExpiresIn());
        return response;
    }

    public AuthResponse verifyMFA(String mfaToken, String code) {
        Map<String, String> body = Map.of("mfa_token", mfaToken, "code", code);
        AuthResponse response = client.request("POST", "/auth/mfa/verify", body, false, AuthResponse.class);
        client.setTokens(response.getAccessToken(), response.getRefreshToken(), response.getExpiresIn());
        return response;
    }

    public TokenPair refreshToken(String refreshToken) {
        Map<String, String> body = Map.of("refresh_token", refreshToken);
        TokenPair response = client.request("POST", "/auth/refresh", body, false, TokenPair.class);
        client.setTokens(response.getAccessToken(), response.getRefreshToken(), response.getExpiresIn());
        return response;
    }

    public void logout(String refreshToken) {
        Map<String, String> body = Map.of("refresh_token", refreshToken);
        client.request("POST", "/auth/logout", body, false, Void.class);
    }

    public User getUser() {
        return client.request("GET", "/auth/me", null, true, User.class);
    }

    public User getUserById(String userId) {
        return client.request("GET", "/auth/users/" + userId, null, true, User.class);
    }

    public String getJWKS() {
        return client.requestRaw("GET", "/auth/jwks", false);
    }
}
