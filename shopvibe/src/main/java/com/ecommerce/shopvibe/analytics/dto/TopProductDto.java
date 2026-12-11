package com.ecommerce.shopvibe.analytics.dto;

import java.math.BigDecimal;

public class TopProductDto {
    private Long productId;
    private String productName;
    private String sku;
    private String imageUrl;
    private long unitsSold;
    private BigDecimal totalRevenue = BigDecimal.ZERO;

    public TopProductDto() {
    }

    public TopProductDto(Long productId, String productName, String sku, String imageUrl, long unitsSold, BigDecimal totalRevenue) {
        this.productId = productId;
        this.productName = productName;
        this.sku = sku;
        this.imageUrl = imageUrl;
        this.unitsSold = unitsSold;
        this.totalRevenue = totalRevenue;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public long getUnitsSold() {
        return unitsSold;
    }

    public void setUnitsSold(long unitsSold) {
        this.unitsSold = unitsSold;
    }

    public BigDecimal getTotalRevenue() {
        return totalRevenue;
    }

    public void setTotalRevenue(BigDecimal totalRevenue) {
        this.totalRevenue = totalRevenue;
    }
}
