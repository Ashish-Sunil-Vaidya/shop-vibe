package com.ecommerce.shopvibe.wishlist.controller;

import com.ecommerce.shopvibe.common.exception.ResourceNotFoundException;
import com.ecommerce.shopvibe.user.model.User;
import com.ecommerce.shopvibe.user.repository.UserRepository;
import com.ecommerce.shopvibe.wishlist.dto.AddToWishlistRequest;
import com.ecommerce.shopvibe.wishlist.dto.WishlistDto;
import com.ecommerce.shopvibe.wishlist.service.WishlistService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/wishlist")
@PreAuthorize("isAuthenticated()")
public class WishlistController {

    private final WishlistService wishlistService;
    private final UserRepository userRepository;

    public WishlistController(WishlistService wishlistService, UserRepository userRepository) {
        this.wishlistService = wishlistService;
        this.userRepository = userRepository;
    }

    private User getAuthenticatedUser(UserDetails userDetails) {
        return userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    @GetMapping
    public ResponseEntity<WishlistDto> getWishlist(@AuthenticationPrincipal UserDetails userDetails) {
        User user = getAuthenticatedUser(userDetails);
        return ResponseEntity.ok(wishlistService.getWishlist(user));
    }

    @PostMapping("/items")
    public ResponseEntity<WishlistDto> addToWishlist(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody AddToWishlistRequest request
    ) {
        User user = getAuthenticatedUser(userDetails);
        return ResponseEntity.ok(wishlistService.addToWishlist(user, request.getProductId()));
    }

    @DeleteMapping("/items/{productId}")
    public ResponseEntity<WishlistDto> removeFromWishlist(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long productId
    ) {
        User user = getAuthenticatedUser(userDetails);
        return ResponseEntity.ok(wishlistService.removeFromWishlist(user, productId));
    }

    @PostMapping("/items/{productId}/move-to-cart")
    public ResponseEntity<WishlistDto> moveToCart(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long productId
    ) {
        User user = getAuthenticatedUser(userDetails);
        return ResponseEntity.ok(wishlistService.moveToCart(user, productId));
    }
}
