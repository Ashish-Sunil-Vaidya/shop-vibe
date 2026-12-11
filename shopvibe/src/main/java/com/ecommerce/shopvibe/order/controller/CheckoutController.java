package com.ecommerce.shopvibe.order.controller;

import com.ecommerce.shopvibe.common.exception.ResourceNotFoundException;
import com.ecommerce.shopvibe.order.dto.CheckoutPreviewRequest;
import com.ecommerce.shopvibe.order.dto.CheckoutPreviewResponse;
import com.ecommerce.shopvibe.order.dto.CheckoutRequest;
import com.ecommerce.shopvibe.order.dto.OrderDto;
import com.ecommerce.shopvibe.order.service.CheckoutService;
import com.ecommerce.shopvibe.user.model.User;
import com.ecommerce.shopvibe.user.repository.UserRepository;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/checkout")
@PreAuthorize("isAuthenticated()")
public class CheckoutController {

    private final CheckoutService checkoutService;
    private final UserRepository userRepository;

    public CheckoutController(CheckoutService checkoutService, UserRepository userRepository) {
        this.checkoutService = checkoutService;
        this.userRepository = userRepository;
    }

    private User getAuthenticatedUser(UserDetails userDetails) {
        return userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    @PostMapping("/preview")
    public ResponseEntity<CheckoutPreviewResponse> previewCheckout(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestBody(required = false) CheckoutPreviewRequest request
    ) {
        User user = getAuthenticatedUser(userDetails);
        CheckoutPreviewRequest previewReq = request != null ? request : new CheckoutPreviewRequest();
        return ResponseEntity.ok(checkoutService.previewCheckout(user, previewReq));
    }

    @PostMapping("/place-order")
    public ResponseEntity<OrderDto> placeOrder(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody CheckoutRequest request
    ) {
        User user = getAuthenticatedUser(userDetails);
        OrderDto orderDto = checkoutService.placeOrder(user, request);
        return ResponseEntity.ok(orderDto);
    }
}
