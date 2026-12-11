package com.ecommerce.shopvibe.coupon.dto;

import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;

public class CouponValidationRequest {

    @NotBlank(message = "Coupon code is required")
    private String code;

    private BigDecimal orderSubtotal;

    public CouponValidationRequest() {
    }

    public CouponValidationRequest(String code, BigDecimal orderSubtotal) {
        this.code = code;
        this.orderSubtotal = orderSubtotal;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public BigDecimal getOrderSubtotal() {
        return orderSubtotal;
    }

    public void setOrderSubtotal(BigDecimal orderSubtotal) {
        this.orderSubtotal = orderSubtotal;
    }
}
