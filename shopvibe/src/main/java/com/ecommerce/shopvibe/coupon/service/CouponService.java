package com.ecommerce.shopvibe.coupon.service;

import com.ecommerce.shopvibe.common.exception.InvalidCouponException;
import com.ecommerce.shopvibe.common.exception.ResourceNotFoundException;
import com.ecommerce.shopvibe.coupon.dto.CouponValidationResponse;
import com.ecommerce.shopvibe.coupon.model.Coupon;
import com.ecommerce.shopvibe.coupon.model.CouponUsage;
import com.ecommerce.shopvibe.coupon.model.DiscountType;
import com.ecommerce.shopvibe.coupon.repository.CouponRepository;
import com.ecommerce.shopvibe.coupon.repository.CouponUsageRepository;
import com.ecommerce.shopvibe.user.model.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

@Service
public class CouponService {

    private final CouponRepository couponRepository;
    private final CouponUsageRepository couponUsageRepository;

    public CouponService(CouponRepository couponRepository, CouponUsageRepository couponUsageRepository) {
        this.couponRepository = couponRepository;
        this.couponUsageRepository = couponUsageRepository;
    }

    @Transactional(readOnly = true)
    public CouponValidationResponse validateCoupon(User user, String code, BigDecimal orderSubtotal) {
        if (code == null || code.trim().isEmpty()) {
            throw new InvalidCouponException("Coupon code is required");
        }

        Coupon coupon = couponRepository.findByCodeIgnoreCase(code.trim())
                .orElseThrow(() -> new InvalidCouponException("Invalid coupon code: " + code));

        if (!Boolean.TRUE.equals(coupon.getActive())) {
            throw new InvalidCouponException("This coupon is no longer active");
        }

        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(coupon.getStartDate())) {
            throw new InvalidCouponException("This coupon is not yet active");
        }
        if (now.isAfter(coupon.getEndDate())) {
            throw new InvalidCouponException("This coupon has expired");
        }

        if (coupon.getUsageLimit() != null && coupon.getUsedCount() >= coupon.getUsageLimit()) {
            throw new InvalidCouponException("Coupon usage limit has been reached");
        }

        if (user != null) {
            long userUsages = couponUsageRepository.countByCouponAndUser(coupon, user);
            if (userUsages >= coupon.getPerUserLimit()) {
                throw new InvalidCouponException("You have already used this coupon the maximum allowed number of times");
            }
        }

        if (orderSubtotal != null && coupon.getMinOrderAmount() != null) {
            if (orderSubtotal.compareTo(coupon.getMinOrderAmount()) < 0) {
                throw new InvalidCouponException("Minimum order amount of $" + coupon.getMinOrderAmount() + " is required to apply this coupon");
            }
        }

        BigDecimal discountAmount = calculateDiscount(coupon, orderSubtotal != null ? orderSubtotal : BigDecimal.ZERO);
        BigDecimal newSubtotal = orderSubtotal != null ? orderSubtotal.subtract(discountAmount).max(BigDecimal.ZERO) : BigDecimal.ZERO;

        return CouponValidationResponse.valid(
                coupon.getCode(),
                coupon.getDiscountType(),
                coupon.getDiscountValue(),
                discountAmount,
                newSubtotal,
                "Coupon applied successfully!"
        );
    }

    public BigDecimal calculateDiscount(Coupon coupon, BigDecimal subtotal) {
        if (subtotal == null || subtotal.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }

        BigDecimal discount;
        if (coupon.getDiscountType() == DiscountType.PERCENTAGE) {
            discount = subtotal.multiply(coupon.getDiscountValue())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            if (coupon.getMaxDiscountAmount() != null && discount.compareTo(coupon.getMaxDiscountAmount()) > 0) {
                discount = coupon.getMaxDiscountAmount();
            }
        } else {
            discount = coupon.getDiscountValue();
        }

        return discount.min(subtotal);
    }

    @Transactional
    public void recordCouponUsage(Coupon coupon, User user, Long orderId, BigDecimal discountApplied) {
        Coupon lockedCoupon = couponRepository.findByIdWithLock(coupon.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Coupon not found"));

        lockedCoupon.setUsedCount(lockedCoupon.getUsedCount() + 1);
        couponRepository.save(lockedCoupon);

        CouponUsage usage = new CouponUsage(lockedCoupon, user, orderId, discountApplied);
        couponUsageRepository.save(usage);
    }
}
