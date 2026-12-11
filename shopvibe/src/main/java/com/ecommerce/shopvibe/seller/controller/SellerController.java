package com.ecommerce.shopvibe.seller.controller;

import com.ecommerce.shopvibe.common.exception.ResourceNotFoundException;
import com.ecommerce.shopvibe.order.dto.OrderDto;
import com.ecommerce.shopvibe.order.dto.UpdateOrderStatusRequest;
import com.ecommerce.shopvibe.seller.dto.InventoryUpdateRequest;
import com.ecommerce.shopvibe.seller.dto.SellerProductRequest;
import com.ecommerce.shopvibe.seller.dto.SellerProductResponse;
import com.ecommerce.shopvibe.seller.service.SellerService;
import com.ecommerce.shopvibe.user.model.User;
import com.ecommerce.shopvibe.user.repository.UserRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/seller")
@PreAuthorize("hasAnyRole('SELLER', 'ADMIN')")
public class SellerController {

    private final SellerService sellerService;
    private final UserRepository userRepository;

    public SellerController(SellerService sellerService, UserRepository userRepository) {
        this.sellerService = sellerService;
        this.userRepository = userRepository;
    }

    private User getAuthenticatedUser(UserDetails userDetails) {
        return userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    @GetMapping("/products")
    public ResponseEntity<List<SellerProductResponse>> getSellerProducts() {
        return ResponseEntity.ok(sellerService.getSellerProducts());
    }

    @PostMapping("/products")
    public ResponseEntity<SellerProductResponse> createProduct(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody SellerProductRequest request
    ) {
        User seller = getAuthenticatedUser(userDetails);
        SellerProductResponse response = sellerService.createProduct(seller, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PatchMapping("/products/{id}/inventory")
    public ResponseEntity<SellerProductResponse> updateInventory(
            @PathVariable Long id,
            @Valid @RequestBody InventoryUpdateRequest request
    ) {
        return ResponseEntity.ok(sellerService.updateInventory(id, request));
    }

    @GetMapping("/orders")
    public ResponseEntity<List<OrderDto>> getFulfillmentOrders() {
        return ResponseEntity.ok(sellerService.getFulfillmentOrders());
    }

    @PatchMapping("/orders/{orderNumber}/status")
    public ResponseEntity<OrderDto> updateFulfillmentStatus(
            @PathVariable String orderNumber,
            @Valid @RequestBody UpdateOrderStatusRequest request
    ) {
        return ResponseEntity.ok(sellerService.updateFulfillmentStatus(
                orderNumber,
                request.getStatus(),
                request.getComment()
        ));
    }
}
