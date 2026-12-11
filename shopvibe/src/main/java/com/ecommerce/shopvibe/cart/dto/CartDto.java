package com.ecommerce.shopvibe.cart.dto;

import com.ecommerce.shopvibe.cart.model.Cart;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class CartDto {

    private Long id;
    private List<CartItemDto> items = new ArrayList<>();
    private int itemCount;
    private BigDecimal subtotal = BigDecimal.ZERO;
    private BigDecimal estimatedTax = BigDecimal.ZERO;
    private BigDecimal shippingCost = BigDecimal.ZERO;
    private BigDecimal total = BigDecimal.ZERO;

    public CartDto() {
    }

    public static CartDto fromEntity(Cart cart) {
        if (cart == null) return new CartDto();
        CartDto dto = new CartDto();
        dto.setId(cart.getId());

        if (cart.getItems() != null) {
            dto.setItems(cart.getItems().stream()
                    .map(CartItemDto::fromEntity)
                    .collect(Collectors.toList()));

            dto.setItemCount(cart.getItems().stream()
                    .mapToInt(i -> i.getQuantity() != null ? i.getQuantity() : 0)
                    .sum());

            BigDecimal subtotal = cart.getItems().stream()
                    .map(i -> i.getSubtotal() != null ? i.getSubtotal() : BigDecimal.ZERO)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            dto.setSubtotal(subtotal);

            // Estimated GST calculation (18%)
            BigDecimal tax = subtotal.multiply(BigDecimal.valueOf(0.18)).setScale(2, RoundingMode.HALF_UP);
            dto.setEstimatedTax(tax);

            // Free shipping over ₹499, else ₹99.00
            BigDecimal shipping = subtotal.compareTo(BigDecimal.valueOf(499.0)) >= 0 || subtotal.compareTo(BigDecimal.ZERO) == 0
                    ? BigDecimal.ZERO
                    : new BigDecimal("99.00");
            dto.setShippingCost(shipping);

            dto.setTotal(subtotal.add(tax).add(shipping));
        }

        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public List<CartItemDto> getItems() {
        return items;
    }

    public void setItems(List<CartItemDto> items) {
        this.items = items;
    }

    public int getItemCount() {
        return itemCount;
    }

    public void setItemCount(int itemCount) {
        this.itemCount = itemCount;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(BigDecimal subtotal) {
        this.subtotal = subtotal;
    }

    public BigDecimal getEstimatedTax() {
        return estimatedTax;
    }

    public void setEstimatedTax(BigDecimal estimatedTax) {
        this.estimatedTax = estimatedTax;
    }

    public BigDecimal getShippingCost() {
        return shippingCost;
    }

    public void setShippingCost(BigDecimal shippingCost) {
        this.shippingCost = shippingCost;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }
}
