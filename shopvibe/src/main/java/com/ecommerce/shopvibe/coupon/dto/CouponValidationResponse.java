package com.ecommerce.shopvibe.coupon.dto;

import com.ecommerce.shopvibe.coupon.model.DiscountType;
import java.math.BigDecimal;

public class CouponValidationResponse {

    private boolean valid;
    private String code;
    private DiscountType discountType;
    private BigDecimal discountValue;
    private BigDecimal discountAmount;
    private BigDecimal newSubtotal;
    private String message;

    public CouponValidationResponse() {
    }

    public CouponValidationResponse(boolean valid, String code, DiscountType discountType,
                                  BigDecimal discountValue, BigDecimal discountAmount,
                                  BigDecimal newSubtotal, String message) {
        this.valid = valid;
        this.code = code;
        this.discountType = discountType;
        this.discountValue = discountValue;
        this.discountAmount = discountAmount;
        this.newSubtotal = newSubtotal;
        this.message = message;
    }

    public static CouponValidationResponse valid(String code, DiscountType discountType,
                                                BigDecimal discountValue, BigDecimal discountAmount,
                                                BigDecimal newSubtotal, String message) {
        return new CouponValidationResponse(true, code, discountType, discountValue, discountAmount, newSubtotal, message);
    }

    public static CouponValidationResponse invalid(String message) {
        return new CouponValidationResponse(false, null, null, BigDecimal.ZERO, BigDecimal.ZERO, null, message);
    }

    public boolean isValid() {
        return valid;
    }

    public void setValid(boolean valid) {
        this.valid = valid;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public DiscountType getDiscountType() {
        return discountType;
    }

    public void setDiscountType(DiscountType discountType) {
        this.discountType = discountType;
    }

    public BigDecimal getDiscountValue() {
        return discountValue;
    }

    public void setDiscountValue(BigDecimal discountValue) {
        this.discountValue = discountValue;
    }

    public BigDecimal getDiscountAmount() {
        return discountAmount;
    }

    public void setDiscountAmount(BigDecimal discountAmount) {
        this.discountAmount = discountAmount;
    }

    public BigDecimal getNewSubtotal() {
        return newSubtotal;
    }

    public void setNewSubtotal(BigDecimal newSubtotal) {
        this.newSubtotal = newSubtotal;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
