package com.ecommerce.shopvibe.order.dto;

import com.ecommerce.shopvibe.order.model.OrderStatus;
import com.ecommerce.shopvibe.order.model.OrderStatusHistory;
import java.time.LocalDateTime;

public class OrderStatusHistoryDto {

    private Long id;
    private OrderStatus status;
    private String comments;
    private LocalDateTime createdAt;

    public OrderStatusHistoryDto() {
    }

    public static OrderStatusHistoryDto fromEntity(OrderStatusHistory history) {
        OrderStatusHistoryDto dto = new OrderStatusHistoryDto();
        dto.setId(history.getId());
        dto.setStatus(history.getStatus());
        dto.setComments(history.getComments());
        dto.setCreatedAt(history.getCreatedAt());
        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }

    public String getComments() {
        return comments;
    }

    public void setComments(String comments) {
        this.comments = comments;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
