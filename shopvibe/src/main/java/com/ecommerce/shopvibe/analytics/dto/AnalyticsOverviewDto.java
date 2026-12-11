package com.ecommerce.shopvibe.analytics.dto;

import java.math.BigDecimal;
import java.util.List;

public class AnalyticsOverviewDto {
    private BigDecimal totalRevenue = BigDecimal.ZERO;
    private long totalOrders;
    private long totalCustomers;
    private long totalProducts;
    private long pendingOrders;
    private long completedOrders;

    private List<DateMetricDto> revenueTimeline;
    private List<CategorySalesDto> salesByCategory;
    private List<TopProductDto> topSellingProducts;
    private List<StatusCountDto> ordersByStatus;
    private List<LowStockAlertDto> lowStockAlerts;

    public AnalyticsOverviewDto() {
    }

    public BigDecimal getTotalRevenue() {
        return totalRevenue;
    }

    public void setTotalRevenue(BigDecimal totalRevenue) {
        this.totalRevenue = totalRevenue;
    }

    public long getTotalOrders() {
        return totalOrders;
    }

    public void setTotalOrders(long totalOrders) {
        this.totalOrders = totalOrders;
    }

    public long getTotalCustomers() {
        return totalCustomers;
    }

    public void setTotalCustomers(long totalCustomers) {
        this.totalCustomers = totalCustomers;
    }

    public long getTotalProducts() {
        return totalProducts;
    }

    public void setTotalProducts(long totalProducts) {
        this.totalProducts = totalProducts;
    }

    public long getPendingOrders() {
        return pendingOrders;
    }

    public void setPendingOrders(long pendingOrders) {
        this.pendingOrders = pendingOrders;
    }

    public long getCompletedOrders() {
        return completedOrders;
    }

    public void setCompletedOrders(long completedOrders) {
        this.completedOrders = completedOrders;
    }

    public List<DateMetricDto> getRevenueTimeline() {
        return revenueTimeline;
    }

    public void setRevenueTimeline(List<DateMetricDto> revenueTimeline) {
        this.revenueTimeline = revenueTimeline;
    }

    public List<CategorySalesDto> getSalesByCategory() {
        return salesByCategory;
    }

    public void setSalesByCategory(List<CategorySalesDto> salesByCategory) {
        this.salesByCategory = salesByCategory;
    }

    public List<TopProductDto> getTopSellingProducts() {
        return topSellingProducts;
    }

    public void setTopSellingProducts(List<TopProductDto> topSellingProducts) {
        this.topSellingProducts = topSellingProducts;
    }

    public List<StatusCountDto> getOrdersByStatus() {
        return ordersByStatus;
    }

    public void setOrdersByStatus(List<StatusCountDto> ordersByStatus) {
        this.ordersByStatus = ordersByStatus;
    }

    public List<LowStockAlertDto> getLowStockAlerts() {
        return lowStockAlerts;
    }

    public void setLowStockAlerts(List<LowStockAlertDto> lowStockAlerts) {
        this.lowStockAlerts = lowStockAlerts;
    }
}
