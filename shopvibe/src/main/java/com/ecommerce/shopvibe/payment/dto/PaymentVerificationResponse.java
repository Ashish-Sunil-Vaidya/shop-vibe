package com.ecommerce.shopvibe.payment.dto;

import java.math.BigDecimal;

public class PaymentVerificationResponse {

    private boolean success;
    private String paymentId;
    private String orderNumber;
    private String paymentStatus;
    private BigDecimal amount;
    private String message;

    public PaymentVerificationResponse() {
    }

    public PaymentVerificationResponse(boolean success, String paymentId, String orderNumber,
                                       String paymentStatus, BigDecimal amount, String message) {
        this.success = success;
        this.paymentId = paymentId;
        this.orderNumber = orderNumber;
        this.paymentStatus = paymentStatus;
        this.amount = amount;
        this.message = message;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getPaymentId() {
        return paymentId;
    }

    public void setPaymentId(String paymentId) {
        this.paymentId = paymentId;
    }

    public String getOrderNumber() {
        return orderNumber;
    }

    public void setOrderNumber(String orderNumber) {
        this.orderNumber = orderNumber;
    }

    public String getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(String paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
