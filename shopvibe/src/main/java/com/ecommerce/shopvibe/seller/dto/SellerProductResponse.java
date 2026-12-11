package com.ecommerce.shopvibe.seller.dto;

import com.ecommerce.shopvibe.catalog.model.Product;
import com.ecommerce.shopvibe.catalog.model.ProductVariant;
import java.math.BigDecimal;

public class SellerProductResponse {

    private Long id;
    private String name;
    private String slug;
    private BigDecimal basePrice;
    private Double discountPercentage;
    private String categoryName;
    private String brandName;
    private Long variantId;
    private String sku;
    private Integer stockQuantity;
    private String imageUrl;
    private String status;

    public SellerProductResponse() {
    }

    public static SellerProductResponse fromEntity(Product product) {
        SellerProductResponse resp = new SellerProductResponse();
        resp.setId(product.getId());
        resp.setName(product.getName());
        resp.setSlug(product.getSlug());
        resp.setBasePrice(product.getBasePrice());
        resp.setDiscountPercentage(product.getDiscountPercentage());
        resp.setStatus(product.getStatus().name());

        if (product.getCategory() != null) {
            resp.setCategoryName(product.getCategory().getName());
        }
        if (product.getBrand() != null) {
            resp.setBrandName(product.getBrand().getName());
        }
        if (!product.getImages().isEmpty()) {
            resp.setImageUrl(product.getImages().get(0).getImageUrl());
        }

        if (!product.getVariants().isEmpty()) {
            ProductVariant firstVariant = product.getVariants().get(0);
            resp.setVariantId(firstVariant.getId());
            resp.setSku(firstVariant.getSku());
            resp.setStockQuantity(firstVariant.getStockQuantity());
        } else {
            resp.setStockQuantity(0);
        }

        return resp;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public BigDecimal getBasePrice() {
        return basePrice;
    }

    public void setBasePrice(BigDecimal basePrice) {
        this.basePrice = basePrice;
    }

    public Double getDiscountPercentage() {
        return discountPercentage;
    }

    public void setDiscountPercentage(Double discountPercentage) {
        this.discountPercentage = discountPercentage;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public String getBrandName() {
        return brandName;
    }

    public void setBrandName(String brandName) {
        this.brandName = brandName;
    }

    public Long getVariantId() {
        return variantId;
    }

    public void setVariantId(Long variantId) {
        this.variantId = variantId;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public Integer getStockQuantity() {
        return stockQuantity;
    }

    public void setStockQuantity(Integer stockQuantity) {
        this.stockQuantity = stockQuantity;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
