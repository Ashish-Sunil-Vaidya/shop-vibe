package com.ecommerce.shopvibe.analytics.dto;

import java.math.BigDecimal;

public class CategorySalesDto {
    private Long categoryId;
    private String categoryName;
    private BigDecimal totalRevenue = BigDecimal.ZERO;
    private long unitsSold;
    private double percentage;

    public CategorySalesDto() {
    }

    public CategorySalesDto(Long categoryId, String categoryName, BigDecimal totalRevenue, long unitsSold, double percentage) {
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.totalRevenue = totalRevenue;
        this.unitsSold = unitsSold;
        this.percentage = percentage;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public BigDecimal getTotalRevenue() {
        return totalRevenue;
    }

    public void setTotalRevenue(BigDecimal totalRevenue) {
        this.totalRevenue = totalRevenue;
    }

    public long getUnitsSold() {
        return unitsSold;
    }

    public void setUnitsSold(long unitsSold) {
        this.unitsSold = unitsSold;
    }

    public double getPercentage() {
        return percentage;
    }

    public void setPercentage(double percentage) {
        this.percentage = percentage;
    }
}
