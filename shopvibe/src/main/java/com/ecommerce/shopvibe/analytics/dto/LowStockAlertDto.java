package com.ecommerce.shopvibe.analytics.dto;

public class LowStockAlertDto {
    private Long productId;
    private String productName;
    private String variantTitle;
    private String sku;
    private Integer currentStock;

    public LowStockAlertDto() {
    }

    public LowStockAlertDto(Long productId, String productName, String variantTitle, String sku, Integer currentStock) {
        this.productId = productId;
        this.productName = productName;
        this.variantTitle = variantTitle;
        this.sku = sku;
        this.currentStock = currentStock;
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

    public String getVariantTitle() {
        return variantTitle;
    }

    public void setVariantTitle(String variantTitle) {
        this.variantTitle = variantTitle;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public Integer getCurrentStock() {
        return currentStock;
    }

    public void setCurrentStock(Integer currentStock) {
        this.currentStock = currentStock;
    }
}
