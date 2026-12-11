package com.ecommerce.shopvibe.auth.dto;

public class GoogleConfigResponse {

    private String clientId;
    private boolean enabled;

    public GoogleConfigResponse() {
    }

    public GoogleConfigResponse(String clientId, boolean enabled) {
        this.clientId = clientId;
        this.enabled = enabled;
    }

    public String getClientId() {
        return clientId;
    }

    public void setClientId(String clientId) {
        this.clientId = clientId;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
}
