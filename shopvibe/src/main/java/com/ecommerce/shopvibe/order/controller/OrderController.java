package com.ecommerce.shopvibe.order.controller;

import com.ecommerce.shopvibe.common.exception.ResourceNotFoundException;
import com.ecommerce.shopvibe.order.dto.CancelOrderRequest;
import com.ecommerce.shopvibe.order.dto.OrderDto;
import com.ecommerce.shopvibe.order.dto.UpdateOrderStatusRequest;
import com.ecommerce.shopvibe.order.service.OrderService;
import com.ecommerce.shopvibe.user.model.User;
import com.ecommerce.shopvibe.user.repository.UserRepository;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
@PreAuthorize("isAuthenticated()")
public class OrderController {

    private final OrderService orderService;
    private final UserRepository userRepository;

    public OrderController(OrderService orderService, UserRepository userRepository) {
        this.orderService = orderService;
        this.userRepository = userRepository;
    }

    private User getAuthenticatedUser(UserDetails userDetails) {
        return userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    @GetMapping
    public ResponseEntity<List<OrderDto>> getUserOrders(@AuthenticationPrincipal UserDetails userDetails) {
        User user = getAuthenticatedUser(userDetails);
        return ResponseEntity.ok(orderService.getUserOrders(user));
    }

    @GetMapping("/{orderNumber}")
    public ResponseEntity<OrderDto> getOrderByOrderNumber(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String orderNumber
    ) {
        User user = getAuthenticatedUser(userDetails);
        return ResponseEntity.ok(orderService.getOrderByOrderNumber(user, orderNumber));
    }

    @PostMapping("/{orderNumber}/cancel")
    public ResponseEntity<OrderDto> cancelOrder(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String orderNumber,
            @RequestBody(required = false) CancelOrderRequest request
    ) {
        User user = getAuthenticatedUser(userDetails);
        String reason = request != null ? request.getReason() : "Customer cancelled order";
        return ResponseEntity.ok(orderService.cancelOrder(user, orderNumber, reason));
    }

    @PatchMapping("/{orderNumber}/status")
    public ResponseEntity<OrderDto> updateOrderStatus(
            @PathVariable String orderNumber,
            @Valid @RequestBody UpdateOrderStatusRequest request
    ) {
        return ResponseEntity.ok(orderService.updateOrderStatus(orderNumber, request.getStatus(), request.getComment()));
    }
}
