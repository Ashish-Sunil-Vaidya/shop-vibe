package com.ecommerce.shopvibe.order.dto;

import com.ecommerce.shopvibe.order.model.DeliveryMethod;

public class CheckoutPreviewRequest {

    private Long addressId;
    private String couponCode;
    private DeliveryMethod deliveryMethod = DeliveryMethod.STANDARD;

    public CheckoutPreviewRequest() {
    }

    public CheckoutPreviewRequest(Long addressId, String couponCode, DeliveryMethod deliveryMethod) {
        this.addressId = addressId;
        this.couponCode = couponCode;
        this.deliveryMethod = deliveryMethod != null ? deliveryMethod : DeliveryMethod.STANDARD;
    }

    public Long getAddressId() {
        return addressId;
    }

    public void setAddressId(Long addressId) {
        this.addressId = addressId;
    }

    public String getCouponCode() {
        return couponCode;
    }

    public void setCouponCode(String couponCode) {
        this.couponCode = couponCode;
    }

    public DeliveryMethod getDeliveryMethod() {
        return deliveryMethod;
    }

    public void setDeliveryMethod(DeliveryMethod deliveryMethod) {
        this.deliveryMethod = deliveryMethod;
    }
}
