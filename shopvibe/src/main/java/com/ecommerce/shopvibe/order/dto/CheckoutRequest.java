package com.ecommerce.shopvibe.order.dto;

import com.ecommerce.shopvibe.order.model.DeliveryMethod;
import com.ecommerce.shopvibe.order.model.PaymentMethod;
import jakarta.validation.constraints.NotNull;

public class CheckoutRequest {

    @NotNull(message = "Shipping address is required")
    private Long addressId;

    private String couponCode;

    private DeliveryMethod deliveryMethod = DeliveryMethod.STANDARD;

    @NotNull(message = "Payment method is required")
    private PaymentMethod paymentMethod;

    private String orderNotes;

    public CheckoutRequest() {
    }

    public CheckoutRequest(Long addressId, String couponCode, DeliveryMethod deliveryMethod,
                           PaymentMethod paymentMethod, String orderNotes) {
        this.addressId = addressId;
        this.couponCode = couponCode;
        this.deliveryMethod = deliveryMethod != null ? deliveryMethod : DeliveryMethod.STANDARD;
        this.paymentMethod = paymentMethod;
        this.orderNotes = orderNotes;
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

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(PaymentMethod paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public String getOrderNotes() {
        return orderNotes;
    }

    public void setOrderNotes(String orderNotes) {
        this.orderNotes = orderNotes;
    }
}
