package com.ecommerce.shopvibe.review.service;

import com.ecommerce.shopvibe.catalog.model.Product;
import com.ecommerce.shopvibe.catalog.repository.ProductRepository;
import com.ecommerce.shopvibe.common.exception.ResourceNotFoundException;
import com.ecommerce.shopvibe.order.repository.OrderItemRepository;
import com.ecommerce.shopvibe.review.dto.ProductReviewSummaryDto;
import com.ecommerce.shopvibe.review.dto.ReviewCreateRequest;
import com.ecommerce.shopvibe.review.dto.ReviewDto;
import com.ecommerce.shopvibe.review.model.Review;
import com.ecommerce.shopvibe.review.model.ReviewStatus;
import com.ecommerce.shopvibe.user.model.User;
import com.ecommerce.shopvibe.review.repository.ReviewRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final ProductRepository productRepository;
    private final OrderItemRepository orderItemRepository;

    public ReviewService(ReviewRepository reviewRepository,
                         ProductRepository productRepository,
                         OrderItemRepository orderItemRepository) {
        this.reviewRepository = reviewRepository;
        this.productRepository = productRepository;
        this.orderItemRepository = orderItemRepository;
    }

    @Transactional(readOnly = true)
    public ProductReviewSummaryDto getProductReviewSummary(Long productId) {
        if (!productRepository.existsById(productId)) {
            throw new ResourceNotFoundException("Product not found with ID: " + productId);
        }

        List<Review> approvedReviews = reviewRepository.findByProductIdAndStatusOrderByCreatedAtDesc(
                productId, ReviewStatus.APPROVED
        );

        Map<Integer, Long> distribution = new HashMap<>();
        for (int i = 1; i <= 5; i++) {
            distribution.put(i, 0L);
        }

        double totalRatingSum = 0;
        for (Review r : approvedReviews) {
            int rating = r.getRating();
            distribution.put(rating, distribution.getOrDefault(rating, 0L) + 1);
            totalRatingSum += rating;
        }

        double avg = approvedReviews.isEmpty() ? 0.0 :
                BigDecimal.valueOf(totalRatingSum / approvedReviews.size())
                        .setScale(1, RoundingMode.HALF_UP)
                        .doubleValue();

        List<ReviewDto> dtos = approvedReviews.stream()
                .map(ReviewDto::fromEntity)
                .collect(Collectors.toList());

        return new ProductReviewSummaryDto(productId, avg, (long) approvedReviews.size(), distribution, dtos);
    }

    @Transactional
    public ReviewDto createOrUpdateReview(Long productId, User user, ReviewCreateRequest request) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with ID: " + productId));

        boolean isVerified = orderItemRepository.existsByOrderUserIdAndProductId(user.getId(), productId);

        Review review = reviewRepository.findByProductIdAndUserId(productId, user.getId())
                .orElseGet(() -> new Review(product, user, request.getRating(), request.getTitle(), request.getComment(), isVerified));

        review.setRating(request.getRating());
        review.setTitle(request.getTitle());
        review.setComment(request.getComment());
        review.setVerifiedPurchase(isVerified);
        review.setStatus(ReviewStatus.APPROVED);

        Review saved = reviewRepository.save(review);
        return ReviewDto.fromEntity(saved);
    }

    @Transactional(readOnly = true)
    public List<ReviewDto> getAllReviewsForAdmin() {
        return reviewRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(ReviewDto::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional
    public ReviewDto moderateReview(Long reviewId, ReviewStatus newStatus) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Review not found with ID: " + reviewId));
        review.setStatus(newStatus);
        Review saved = reviewRepository.save(review);
        return ReviewDto.fromEntity(saved);
    }

    @Transactional
    public void deleteReview(Long reviewId) {
        if (!reviewRepository.existsById(reviewId)) {
            throw new ResourceNotFoundException("Review not found with ID: " + reviewId);
        }
        reviewRepository.deleteById(reviewId);
    }
}
