package com.ecommerce.shopvibe.cart.dto;

import com.ecommerce.shopvibe.cart.model.CartItem;
import java.math.BigDecimal;

public class CartItemDto {

    private Long id;
    private Long productId;
    private String productName;
    private String productSlug;
    private String productImageUrl;
    private Long variantId;
    private String variantTitle;
    private String variantSku;
    private BigDecimal unitPrice;
    private Integer quantity;
    private BigDecimal subtotal;
    private boolean inStock;
    private Integer maxAvailableStock;

    public CartItemDto() {
    }

    public static CartItemDto fromEntity(CartItem item) {
        if (item == null) return null;
        CartItemDto dto = new CartItemDto();
        dto.setId(item.getId());
        dto.setProductId(item.getProduct().getId());
        dto.setProductName(item.getProduct().getName());
        dto.setProductSlug(item.getProduct().getSlug());
        dto.setProductImageUrl(item.getProduct().getPrimaryImageUrl());

        if (item.getVariant() != null) {
            dto.setVariantId(item.getVariant().getId());
            dto.setVariantTitle(item.getVariant().getTitle());
            dto.setVariantSku(item.getVariant().getSku());
            dto.setMaxAvailableStock(item.getVariant().getStockQuantity());
            dto.setInStock(item.getVariant().getStockQuantity() >= item.getQuantity());
        } else {
            dto.setMaxAvailableStock(item.getProduct().getTotalStock());
            dto.setInStock(item.getProduct().getTotalStock() >= item.getQuantity());
        }

        dto.setUnitPrice(item.getUnitPrice());
        dto.setQuantity(item.getQuantity());
        dto.setSubtotal(item.getSubtotal());

        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public String getProductSlug() {
        return productSlug;
    }

    public void setProductSlug(String productSlug) {
        this.productSlug = productSlug;
    }

    public String getProductImageUrl() {
        return productImageUrl;
    }

    public void setProductImageUrl(String productImageUrl) {
        this.productImageUrl = productImageUrl;
    }

    public Long getVariantId() {
        return variantId;
    }

    public void setVariantId(Long variantId) {
        this.variantId = variantId;
    }

    public String getVariantTitle() {
        return variantTitle;
    }

    public void setVariantTitle(String variantTitle) {
        this.variantTitle = variantTitle;
    }

    public String getVariantSku() {
        return variantSku;
    }

    public void setVariantSku(String variantSku) {
        this.variantSku = variantSku;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(BigDecimal subtotal) {
        this.subtotal = subtotal;
    }

    public boolean isInStock() {
        return inStock;
    }

    public void setInStock(boolean inStock) {
        this.inStock = inStock;
    }

    public Integer getMaxAvailableStock() {
        return maxAvailableStock;
    }

    public void setMaxAvailableStock(Integer maxAvailableStock) {
        this.maxAvailableStock = maxAvailableStock;
    }
}
