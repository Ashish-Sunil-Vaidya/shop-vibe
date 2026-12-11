package com.ecommerce.shopvibe.catalog.dto;

import com.ecommerce.shopvibe.catalog.model.Product;
import com.ecommerce.shopvibe.catalog.model.ProductStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

public class ProductDetailDto {

    private Long id;
    private String name;
    private String slug;
    private String description;
    private BigDecimal basePrice;
    private Double discountPercentage;
    private BigDecimal effectivePrice;
    private ProductStatus status;
    private CategoryDto category;
    private BrandDto brand;
    private List<ProductImageDto> images;
    private List<ProductVariantDto> variants;
    private Integer totalStock;
    private boolean inStock;
    private LocalDateTime createdAt;

    public ProductDetailDto() {
    }

    public static ProductDetailDto fromEntity(Product product) {
        if (product == null) return null;
        ProductDetailDto dto = new ProductDetailDto();
        dto.setId(product.getId());
        dto.setName(product.getName());
        dto.setSlug(product.getSlug());
        dto.setDescription(product.getDescription());
        dto.setBasePrice(product.getBasePrice());
        dto.setDiscountPercentage(product.getDiscountPercentage());
        dto.setEffectivePrice(product.getEffectivePrice());
        dto.setStatus(product.getStatus());
        dto.setCategory(CategoryDto.fromEntity(product.getCategory()));
        dto.setBrand(BrandDto.fromEntity(product.getBrand()));

        if (product.getImages() != null) {
            dto.setImages(product.getImages().stream()
                    .map(ProductImageDto::fromEntity)
                    .collect(Collectors.toList()));
        }

        if (product.getVariants() != null) {
            dto.setVariants(product.getVariants().stream()
                    .map(ProductVariantDto::fromEntity)
                    .collect(Collectors.toList()));
        }

        Integer stock = product.getTotalStock();
        dto.setTotalStock(stock);
        dto.setInStock(stock != null && stock > 0);
        dto.setCreatedAt(product.getCreatedAt());

        return dto;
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

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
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

    public BigDecimal getEffectivePrice() {
        return effectivePrice;
    }

    public void setEffectivePrice(BigDecimal effectivePrice) {
        this.effectivePrice = effectivePrice;
    }

    public ProductStatus getStatus() {
        return status;
    }

    public void setStatus(ProductStatus status) {
        this.status = status;
    }

    public CategoryDto getCategory() {
        return category;
    }

    public void setCategory(CategoryDto category) {
        this.category = category;
    }

    public BrandDto getBrand() {
        return brand;
    }

    public void setBrand(BrandDto brand) {
        this.brand = brand;
    }

    public List<ProductImageDto> getImages() {
        return images;
    }

    public void setImages(List<ProductImageDto> images) {
        this.images = images;
    }

    public List<ProductVariantDto> getVariants() {
        return variants;
    }

    public void setVariants(List<ProductVariantDto> variants) {
        this.variants = variants;
    }

    public Integer getTotalStock() {
        return totalStock;
    }

    public void setTotalStock(Integer totalStock) {
        this.totalStock = totalStock;
    }

    public boolean isInStock() {
        return inStock;
    }

    public void setInStock(boolean inStock) {
        this.inStock = inStock;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
