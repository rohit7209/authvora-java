package com.authvora.sdk;

/**
 * Main entry point for the Authvora Java SDK.
 *
 * <pre>{@code
 * Authvora authvora = new Authvora(
 *     AuthvoraConfig.builder("your-tenant-id").build()
 * );
 *
 * AuthResponse response = authvora.auth().register("alice@example.com", "password123", "Alice");
 * }</pre>
 */
public class Authvora {

    private final AuthvoraClient client;
    private final AuthvoraAuth auth;

    public Authvora(AuthvoraConfig config) {
        this.client = new AuthvoraClient(config);
        this.auth = new AuthvoraAuth(client);
    }

    public AuthvoraAuth auth() {
        return auth;
    }

    public AuthvoraClient client() {
        return client;
    }
}
