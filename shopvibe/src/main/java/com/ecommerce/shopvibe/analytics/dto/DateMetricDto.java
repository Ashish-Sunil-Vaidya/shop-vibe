package com.ecommerce.shopvibe.analytics.dto;

import java.math.BigDecimal;

public class DateMetricDto {
    private String date;
    private BigDecimal revenue = BigDecimal.ZERO;
    private long orderCount;
    private long newCustomers;

    public DateMetricDto() {
    }

    public DateMetricDto(String date, BigDecimal revenue, long orderCount, long newCustomers) {
        this.date = date;
        this.revenue = revenue;
        this.orderCount = orderCount;
        this.newCustomers = newCustomers;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public BigDecimal getRevenue() {
        return revenue;
    }

    public void setRevenue(BigDecimal revenue) {
        this.revenue = revenue;
    }

    public long getOrderCount() {
        return orderCount;
    }

    public void setOrderCount(long orderCount) {
        this.orderCount = orderCount;
    }

    public long getNewCustomers() {
        return newCustomers;
    }

    public void setNewCustomers(long newCustomers) {
        this.newCustomers = newCustomers;
    }
}
