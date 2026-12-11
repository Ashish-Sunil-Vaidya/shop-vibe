package com.ecommerce.shopvibe.auth.dto;

public class OtpResponse {

    private String message;
    private long expiresInSeconds;
    private String email;

    public OtpResponse() {
    }

    public OtpResponse(String message, long expiresInSeconds, String email) {
        this.message = message;
        this.expiresInSeconds = expiresInSeconds;
        this.email = email;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public long getExpiresInSeconds() {
        return expiresInSeconds;
    }

    public void setExpiresInSeconds(long expiresInSeconds) {
        this.expiresInSeconds = expiresInSeconds;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
}
