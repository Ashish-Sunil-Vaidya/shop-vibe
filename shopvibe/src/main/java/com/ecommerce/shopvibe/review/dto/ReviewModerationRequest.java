package com.ecommerce.shopvibe.review.dto;

import com.ecommerce.shopvibe.review.model.ReviewStatus;
import jakarta.validation.constraints.NotNull;

public class ReviewModerationRequest {

    @NotNull(message = "Review status is required")
    private ReviewStatus status;

    public ReviewModerationRequest() {
    }

    public ReviewModerationRequest(ReviewStatus status) {
        this.status = status;
    }

    public ReviewStatus getStatus() {
        return status;
    }

    public void setStatus(ReviewStatus status) {
        this.status = status;
    }
}
