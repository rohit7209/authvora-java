package com.authvora.sdk;

public class AuthvoraConfig {

    public static final String DEFAULT_BASE_URL = "https://api.authvora.com";

    private final String tenantId;
    private final String baseUrl;
    private final String apiKey;

    private AuthvoraConfig(Builder builder) {
        this.tenantId = builder.tenantId;
        this.baseUrl = builder.baseUrl != null ? builder.baseUrl.replaceAll("/$", "") : DEFAULT_BASE_URL;
        this.apiKey = builder.apiKey;
    }

    public String getTenantId() { return tenantId; }
    public String getBaseUrl() { return baseUrl; }
    public String getApiKey() { return apiKey; }

    public static Builder builder(String tenantId) {
        return new Builder(tenantId);
    }

    public static class Builder {
        private final String tenantId;
        private String baseUrl;
        private String apiKey;

        private Builder(String tenantId) {
            if (tenantId == null || tenantId.isBlank()) {
                throw new IllegalArgumentException("tenantId is required");
            }
            this.tenantId = tenantId;
        }

        public Builder baseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
            return this;
        }

        public Builder apiKey(String apiKey) {
            this.apiKey = apiKey;
            return this;
        }

        public AuthvoraConfig build() {
            return new AuthvoraConfig(this);
        }
    }
}
