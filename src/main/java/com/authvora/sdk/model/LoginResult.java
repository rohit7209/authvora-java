package com.authvora.sdk.model;

/**
 * Wraps the login response which can be either a full AuthResponse
 * or an MFARequiredResponse when two-factor is enabled.
 */
public class LoginResult {

    private final AuthResponse authResponse;
    private final MFARequiredResponse mfaRequired;

    private LoginResult(AuthResponse authResponse, MFARequiredResponse mfaRequired) {
        this.authResponse = authResponse;
        this.mfaRequired = mfaRequired;
    }

    public static LoginResult authenticated(AuthResponse response) {
        return new LoginResult(response, null);
    }

    public static LoginResult mfaRequired(MFARequiredResponse response) {
        return new LoginResult(null, response);
    }

    public boolean isMfaRequired() {
        return mfaRequired != null;
    }

    public AuthResponse getAuthResponse() { return authResponse; }
    public MFARequiredResponse getMfaRequiredResponse() { return mfaRequired; }
}
