package com.ecommerce.shopvibe.wishlist.dto;

import com.ecommerce.shopvibe.wishlist.model.WishlistItem;
import java.math.BigDecimal;

public class WishlistItemDto {

    private Long id;
    private Long productId;
    private String productName;
    private String productSlug;
    private String productImageUrl;
    private BigDecimal price;
    private boolean inStock;

    public WishlistItemDto() {
    }

    public static WishlistItemDto fromEntity(WishlistItem item) {
        if (item == null) return null;
        WishlistItemDto dto = new WishlistItemDto();
        dto.setId(item.getId());
        dto.setProductId(item.getProduct().getId());
        dto.setProductName(item.getProduct().getName());
        dto.setProductSlug(item.getProduct().getSlug());
        dto.setProductImageUrl(item.getProduct().getPrimaryImageUrl());
        dto.setPrice(item.getProduct().getEffectivePrice());
        dto.setInStock(item.getProduct().getTotalStock() > 0);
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

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public boolean isInStock() {
        return inStock;
    }

    public void setInStock(boolean inStock) {
        this.inStock = inStock;
    }
}
