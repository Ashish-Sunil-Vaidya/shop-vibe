package com.ecommerce.shopvibe.auth.service;

import com.ecommerce.shopvibe.auth.dto.GoogleTokenPayload;
import com.ecommerce.shopvibe.common.exception.BadRequestException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Instant;

@Service
public class GoogleTokenVerifierService {

    private static final String GOOGLE_TOKENINFO_URL = "https://oauth2.googleapis.com/tokeninfo?id_token={idToken}";

    @Value("${app.google.client-id:}")
    private String googleClientId;

    private RestClient restClient;

    public GoogleTokenVerifierService() {
        this.restClient = RestClient.create();
    }

    public boolean isConfigured() {
        return googleClientId != null && !googleClientId.trim().isEmpty();
    }

    public String getClientId() {
        return isConfigured() ? googleClientId.trim() : "";
    }

    public GoogleTokenPayload verify(String idToken) {
        if (!isConfigured()) {
            throw new BadRequestException("Google Sign-In is not configured on the server yet.");
        }
        if (idToken == null || idToken.trim().isEmpty()) {
            throw new BadRequestException("Google ID token is required.");
        }

        GoogleTokenInfoResponse tokenInfo;
        try {
            tokenInfo = restClient.get()
                    .uri(GOOGLE_TOKENINFO_URL, idToken.trim())
                    .retrieve()
                    .body(GoogleTokenInfoResponse.class);
        } catch (RestClientException ex) {
            throw new BadRequestException("Invalid or expired Google Sign-In credential.");
        }

        if (tokenInfo == null || tokenInfo.getEmail() == null || tokenInfo.getEmail().isBlank()) {
            throw new BadRequestException("Unable to verify Google account email.");
        }

        if (!"true".equalsIgnoreCase(tokenInfo.getEmail_verified())) {
            throw new BadRequestException("Your Google account email must be verified before signing in.");
        }

        String issuer = tokenInfo.getIss();
        if (!"https://accounts.google.com".equals(issuer) && !"accounts.google.com".equals(issuer)) {
            throw new BadRequestException("Untrusted Google token issuer.");
        }

        if (!getClientId().equals(tokenInfo.getAud())) {
            throw new BadRequestException("Google token audience mismatch.");
        }

        if (tokenInfo.getExp() != null && !tokenInfo.getExp().isBlank()) {
            try {
                long expiryEpoch = Long.parseLong(tokenInfo.getExp());
                if (expiryEpoch <= Instant.now().getEpochSecond()) {
                    throw new BadRequestException("Google Sign-In session has expired. Please try again.");
                }
            } catch (NumberFormatException ignored) {
                throw new BadRequestException("Malformed Google token expiration.");
            }
        }

        String normalizedEmail = tokenInfo.getEmail().trim().toLowerCase();
        String displayName = (tokenInfo.getName() != null && !tokenInfo.getName().isBlank())
                ? tokenInfo.getName().trim()
                : normalizedEmail.substring(0, normalizedEmail.indexOf('@'));

        return new GoogleTokenPayload(
                tokenInfo.getSub(),
                normalizedEmail,
                true,
                displayName,
                tokenInfo.getPicture()
        );
    }

    public static class GoogleTokenInfoResponse {
        private String sub;
        private String email;
        private String email_verified;
        private String name;
        private String picture;
        private String aud;
        private String iss;
        private String exp;

        public String getSub() {
            return sub;
        }

        public void setSub(String sub) {
            this.sub = sub;
        }

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }

        public String getEmail_verified() {
            return email_verified;
        }

        public void setEmail_verified(String email_verified) {
            this.email_verified = email_verified;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getPicture() {
            return picture;
        }

        public void setPicture(String picture) {
            this.picture = picture;
        }

        public String getAud() {
            return aud;
        }

        public void setAud(String aud) {
            this.aud = aud;
        }

        public String getIss() {
            return iss;
        }

        public void setIss(String iss) {
            this.iss = iss;
        }

        public String getExp() {
            return exp;
        }

        public void setExp(String exp) {
            this.exp = exp;
        }
    }
}
