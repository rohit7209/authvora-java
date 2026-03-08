package com.authvora.sdk.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public class MFARequiredResponse {

    @JsonProperty("mfa_required")
    private boolean mfaRequired;

    @JsonProperty("mfa_token")
    private String mfaToken;

    public MFARequiredResponse() {}

    public boolean isMfaRequired() { return mfaRequired; }
    public String getMfaToken() { return mfaToken; }

    public void setMfaRequired(boolean mfaRequired) { this.mfaRequired = mfaRequired; }
    public void setMfaToken(String mfaToken) { this.mfaToken = mfaToken; }
}
