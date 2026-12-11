package com.ecommerce.shopvibe.seller.dto;

import jakarta.validation.constraints.NotNull;

public class InventoryUpdateRequest {

    private Long variantId;

    @NotNull(message = "Stock quantity is required")
    private Integer stockQuantity;

    private String operation = "SET"; // "SET" or "ADD"

    public InventoryUpdateRequest() {
    }

    public InventoryUpdateRequest(Long variantId, Integer stockQuantity, String operation) {
        this.variantId = variantId;
        this.stockQuantity = stockQuantity;
        this.operation = operation != null ? operation : "SET";
    }

    public Long getVariantId() {
        return variantId;
    }

    public void setVariantId(Long variantId) {
        this.variantId = variantId;
    }

    public Integer getStockQuantity() {
        return stockQuantity;
    }

    public void setStockQuantity(Integer stockQuantity) {
        this.stockQuantity = stockQuantity;
    }

    public String getOperation() {
        return operation;
    }

    public void setOperation(String operation) {
        this.operation = operation;
    }
}
