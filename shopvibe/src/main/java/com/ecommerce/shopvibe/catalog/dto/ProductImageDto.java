package com.ecommerce.shopvibe.catalog.dto;

import com.ecommerce.shopvibe.catalog.model.ProductImage;

public class ProductImageDto {

    private Long id;
    private String imageUrl;
    private boolean primary;
    private Integer sortOrder;

    public ProductImageDto() {
    }

    public ProductImageDto(Long id, String imageUrl, boolean primary, Integer sortOrder) {
        this.id = id;
        this.imageUrl = imageUrl;
        this.primary = primary;
        this.sortOrder = sortOrder;
    }

    public static ProductImageDto fromEntity(ProductImage image) {
        if (image == null) return null;
        return new ProductImageDto(
                image.getId(),
                image.getImageUrl(),
                image.isPrimary(),
                image.getSortOrder()
        );
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public boolean isPrimary() {
        return primary;
    }

    public void setPrimary(boolean primary) {
        this.primary = primary;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }
}
