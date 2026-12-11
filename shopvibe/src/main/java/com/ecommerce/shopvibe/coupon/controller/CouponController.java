package com.ecommerce.shopvibe.coupon.controller;

import com.ecommerce.shopvibe.common.exception.ResourceNotFoundException;
import com.ecommerce.shopvibe.coupon.dto.CouponValidationRequest;
import com.ecommerce.shopvibe.coupon.dto.CouponValidationResponse;
import com.ecommerce.shopvibe.coupon.service.CouponService;
import com.ecommerce.shopvibe.user.model.User;
import com.ecommerce.shopvibe.user.repository.UserRepository;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/coupons")
public class CouponController {

    private final CouponService couponService;
    private final UserRepository userRepository;

    public CouponController(CouponService couponService, UserRepository userRepository) {
        this.couponService = couponService;
        this.userRepository = userRepository;
    }

    @PostMapping("/validate")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<CouponValidationResponse> validateCoupon(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody CouponValidationRequest request
    ) {
        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        CouponValidationResponse response = couponService.validateCoupon(user, request.getCode(), request.getOrderSubtotal());
        return ResponseEntity.ok(response);
    }
}
