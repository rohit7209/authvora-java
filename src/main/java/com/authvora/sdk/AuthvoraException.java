package com.authvora.sdk;

public class AuthvoraException extends RuntimeException {

    private final String code;
    private final int status;

    public AuthvoraException(String code, String message, int status) {
        super(message);
        this.code = code;
        this.status = status;
    }

    public AuthvoraException(String code, String message, int status, Throwable cause) {
        super(message, cause);
        this.code = code;
        this.status = status;
    }

    public String getCode() { return code; }
    public int getStatus() { return status; }

    @Override
    public String toString() {
        return String.format("AuthvoraException{code='%s', status=%d, message='%s'}", code, status, getMessage());
    }
}
