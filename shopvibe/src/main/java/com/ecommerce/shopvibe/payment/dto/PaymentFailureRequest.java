package com.ecommerce.shopvibe.payment.dto;

import jakarta.validation.constraints.NotBlank;

public class PaymentFailureRequest {

    @NotBlank(message = "Order number is required")
    private String orderNumber;

    private String razorpayOrderId;

    private String failureReason;

    public PaymentFailureRequest() {
    }

    public String getOrderNumber() {
        return orderNumber;
    }

    public void setOrderNumber(String orderNumber) {
        this.orderNumber = orderNumber;
    }

    public String getRazorpayOrderId() {
        return razorpayOrderId;
    }

    public void setRazorpayOrderId(String razorpayOrderId) {
        this.razorpayOrderId = razorpayOrderId;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public void setFailureReason(String failureReason) {
        this.failureReason = failureReason;
    }
}
