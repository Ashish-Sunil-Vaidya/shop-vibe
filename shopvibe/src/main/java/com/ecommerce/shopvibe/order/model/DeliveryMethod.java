package com.ecommerce.shopvibe.order.model;

import java.math.BigDecimal;

public enum DeliveryMethod {
    STANDARD("Standard Delivery (3-5 business days)", new BigDecimal("99.00")),
    EXPRESS("Express Delivery (1-2 business days)", new BigDecimal("199.00"));

    private final String label;
    private final BigDecimal baseCost;

    DeliveryMethod(String label, BigDecimal baseCost) {
        this.label = label;
        this.baseCost = baseCost;
    }

    public String getLabel() {
        return label;
    }

    public BigDecimal getBaseCost() {
        return baseCost;
    }
}
