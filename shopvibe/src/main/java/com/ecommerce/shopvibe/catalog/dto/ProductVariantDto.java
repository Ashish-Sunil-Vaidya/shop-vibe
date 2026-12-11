package com.ecommerce.shopvibe.catalog.dto;

import com.ecommerce.shopvibe.catalog.model.ProductVariant;
import java.math.BigDecimal;

public class ProductVariantDto {

    private Long id;
    private String sku;
    private String title;
    private BigDecimal price;
    private Integer stockQuantity;

    public ProductVariantDto() {
    }

    public ProductVariantDto(Long id, String sku, String title, BigDecimal price, Integer stockQuantity) {
        this.id = id;
        this.sku = sku;
        this.title = title;
        this.price = price;
        this.stockQuantity = stockQuantity;
    }

    public static ProductVariantDto fromEntity(ProductVariant variant) {
        if (variant == null) return null;
        return new ProductVariantDto(
                variant.getId(),
                variant.getSku(),
                variant.getTitle(),
                variant.getPrice(),
                variant.getStockQuantity()
        );
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public Integer getStockQuantity() {
        return stockQuantity;
    }

    public void setStockQuantity(Integer stockQuantity) {
        this.stockQuantity = stockQuantity;
    }
}
