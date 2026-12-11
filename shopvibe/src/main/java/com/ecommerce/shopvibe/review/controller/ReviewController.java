package com.ecommerce.shopvibe.review.controller;

import com.ecommerce.shopvibe.common.exception.ResourceNotFoundException;
import com.ecommerce.shopvibe.review.dto.ProductReviewSummaryDto;
import com.ecommerce.shopvibe.review.dto.ReviewCreateRequest;
import com.ecommerce.shopvibe.review.dto.ReviewDto;
import com.ecommerce.shopvibe.review.dto.ReviewModerationRequest;
import com.ecommerce.shopvibe.review.service.ReviewService;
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
public class ReviewController {

    private final ReviewService reviewService;
    private final UserRepository userRepository;

    public ReviewController(ReviewService reviewService, UserRepository userRepository) {
        this.reviewService = reviewService;
        this.userRepository = userRepository;
    }

    private User getAuthenticatedUser(UserDetails userDetails) {
        return userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    @GetMapping("/api/products/{productId}/reviews")
    public ResponseEntity<ProductReviewSummaryDto> getProductReviews(@PathVariable Long productId) {
        return ResponseEntity.ok(reviewService.getProductReviewSummary(productId));
    }

    @PostMapping("/api/products/{productId}/reviews")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ReviewDto> submitReview(@PathVariable Long productId,
                                                  @AuthenticationPrincipal UserDetails userDetails,
                                                  @Valid @RequestBody ReviewCreateRequest request) {
        User user = getAuthenticatedUser(userDetails);
        ReviewDto created = reviewService.createOrUpdateReview(productId, user, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/api/admin/reviews")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<ReviewDto>> getAllReviewsAdmin() {
        return ResponseEntity.ok(reviewService.getAllReviewsForAdmin());
    }

    @PatchMapping("/api/admin/reviews/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ReviewDto> moderateReview(@PathVariable Long id,
                                                    @Valid @RequestBody ReviewModerationRequest request) {
        return ResponseEntity.ok(reviewService.moderateReview(id, request.getStatus()));
    }

    @DeleteMapping("/api/admin/reviews/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteReview(@PathVariable Long id) {
        reviewService.deleteReview(id);
        return ResponseEntity.noContent().build();
    }
}
