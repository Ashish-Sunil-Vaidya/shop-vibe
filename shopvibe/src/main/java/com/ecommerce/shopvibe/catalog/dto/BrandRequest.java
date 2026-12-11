package com.ecommerce.shopvibe.catalog.dto;

import jakarta.validation.constraints.NotBlank;

public class BrandRequest {

    @NotBlank(message = "Brand name is required")
    private String name;

    private String logoUrl;

    public BrandRequest() {
    }

    public BrandRequest(String name, String logoUrl) {
        this.name = name;
        this.logoUrl = logoUrl;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getLogoUrl() {
        return logoUrl;
    }

    public void setLogoUrl(String logoUrl) {
        this.logoUrl = logoUrl;
    }
}
