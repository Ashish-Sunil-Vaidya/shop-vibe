package com.ecommerce.shopvibe.payment.controller;

import com.ecommerce.shopvibe.common.exception.ResourceNotFoundException;
import com.ecommerce.shopvibe.payment.dto.*;
import com.ecommerce.shopvibe.payment.service.PaymentService;
import com.ecommerce.shopvibe.user.model.User;
import com.ecommerce.shopvibe.user.repository.UserRepository;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/payments")
@PreAuthorize("isAuthenticated()")
public class PaymentController {

    private final PaymentService paymentService;
    private final UserRepository userRepository;

    public PaymentController(PaymentService paymentService, UserRepository userRepository) {
        this.paymentService = paymentService;
        this.userRepository = userRepository;
    }

    private User getAuthenticatedUser(UserDetails userDetails) {
        return userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    @PostMapping("/create-order")
    public ResponseEntity<PaymentOrderResponse> createPaymentOrder(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestBody Map<String, String> request
    ) {
        User user = getAuthenticatedUser(userDetails);
        String orderNumber = request.get("orderNumber");
        if (orderNumber == null || orderNumber.isBlank()) {
            throw new IllegalArgumentException("orderNumber is required");
        }
        return ResponseEntity.ok(paymentService.createPaymentOrder(user, orderNumber));
    }

    @PostMapping("/verify")
    public ResponseEntity<PaymentVerificationResponse> verifyPayment(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody PaymentVerificationRequest request
    ) {
        User user = getAuthenticatedUser(userDetails);
        return ResponseEntity.ok(paymentService.verifyPayment(user, request));
    }

    @PostMapping("/fail")
    public ResponseEntity<Map<String, String>> recordPaymentFailure(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody PaymentFailureRequest request
    ) {
        User user = getAuthenticatedUser(userDetails);
        paymentService.recordPaymentFailure(user, request);
        return ResponseEntity.ok(Map.of("message", "Payment failure recorded successfully"));
    }

    @GetMapping("/order/{orderNumber}")
    public ResponseEntity<List<PaymentDto>> getOrderPayments(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String orderNumber
    ) {
        User user = getAuthenticatedUser(userDetails);
        return ResponseEntity.ok(paymentService.getOrderPayments(user, orderNumber));
    }
}
