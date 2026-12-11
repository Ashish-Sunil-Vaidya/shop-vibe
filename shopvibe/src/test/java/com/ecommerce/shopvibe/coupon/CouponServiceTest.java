package com.ecommerce.shopvibe.coupon;

import com.ecommerce.shopvibe.common.exception.InvalidCouponException;
import com.ecommerce.shopvibe.coupon.dto.CouponValidationResponse;
import com.ecommerce.shopvibe.coupon.model.Coupon;
import com.ecommerce.shopvibe.coupon.model.DiscountType;
import com.ecommerce.shopvibe.coupon.repository.CouponRepository;
import com.ecommerce.shopvibe.coupon.repository.CouponUsageRepository;
import com.ecommerce.shopvibe.coupon.service.CouponService;
import com.ecommerce.shopvibe.user.model.Role;
import com.ecommerce.shopvibe.user.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CouponServiceTest {

    @Mock
    private CouponRepository couponRepository;

    @Mock
    private CouponUsageRepository couponUsageRepository;

    @InjectMocks
    private CouponService couponService;

    private User testUser;
    private Coupon activePercentageCoupon;
    private Coupon activeFixedCoupon;

    @BeforeEach
    void setUp() {
        testUser = new User("Rahul Sharma", "rahul@test.com", "secret", Role.CUSTOMER);

        activePercentageCoupon = new Coupon();
        activePercentageCoupon.setCode("FESTIVE20");
        activePercentageCoupon.setDiscountType(DiscountType.PERCENTAGE);
        activePercentageCoupon.setDiscountValue(new BigDecimal("20.00")); // 20%
        activePercentageCoupon.setMinOrderAmount(new BigDecimal("500.00"));
        activePercentageCoupon.setMaxDiscountAmount(new BigDecimal("300.00")); // Cap at 300
        activePercentageCoupon.setStartDate(LocalDateTime.now().minusDays(1));
        activePercentageCoupon.setEndDate(LocalDateTime.now().plusDays(10));
        activePercentageCoupon.setActive(true);
        activePercentageCoupon.setUsageLimit(100);
        activePercentageCoupon.setUsedCount(5);
        activePercentageCoupon.setPerUserLimit(2);

        activeFixedCoupon = new Coupon();
        activeFixedCoupon.setCode("FLAT150");
        activeFixedCoupon.setDiscountType(DiscountType.FIXED_AMOUNT);
        activeFixedCoupon.setDiscountValue(new BigDecimal("150.00"));
        activeFixedCoupon.setMinOrderAmount(new BigDecimal("600.00"));
        activeFixedCoupon.setStartDate(LocalDateTime.now().minusDays(1));
        activeFixedCoupon.setEndDate(LocalDateTime.now().plusDays(10));
        activeFixedCoupon.setActive(true);
        activeFixedCoupon.setUsageLimit(50);
        activeFixedCoupon.setUsedCount(0);
        activeFixedCoupon.setPerUserLimit(1);
    }

    @Test
    @DisplayName("Should correctly calculate percentage discount within cap")
    void testPercentageDiscountWithinCap() {
        // Subtotal = 1000. 20% of 1000 = 200. Max cap = 300. Result = 200
        BigDecimal discount = couponService.calculateDiscount(activePercentageCoupon, new BigDecimal("1000.00"));
        assertThat(discount).isEqualByComparingTo(new BigDecimal("200.00"));
    }

    @Test
    @DisplayName("Should cap percentage discount when exceeding maxDiscountAmount")
    void testPercentageDiscountExceedingCap() {
        // Subtotal = 2000. 20% of 2000 = 400. Max cap = 300. Result = 300
        BigDecimal discount = couponService.calculateDiscount(activePercentageCoupon, new BigDecimal("2000.00"));
        assertThat(discount).isEqualByComparingTo(new BigDecimal("300.00"));
    }

    @Test
    @DisplayName("Should correctly calculate fixed amount discount")
    void testFixedDiscountCalculation() {
        // Subtotal = 800. Fixed = 150. Result = 150
        BigDecimal discount = couponService.calculateDiscount(activeFixedCoupon, new BigDecimal("800.00"));
        assertThat(discount).isEqualByComparingTo(new BigDecimal("150.00"));
    }

    @Test
    @DisplayName("Should validate and apply coupon successfully")
    void testValidateCouponSuccess() {
        when(couponRepository.findByCodeIgnoreCase("FESTIVE20")).thenReturn(Optional.of(activePercentageCoupon));
        when(couponUsageRepository.countByCouponAndUser(activePercentageCoupon, testUser)).thenReturn(0L);

        CouponValidationResponse response = couponService.validateCoupon(testUser, "FESTIVE20", new BigDecimal("1000.00"));

        assertThat(response.isValid()).isTrue();
        assertThat(response.getCode()).isEqualTo("FESTIVE20");
        assertThat(response.getDiscountAmount()).isEqualByComparingTo(new BigDecimal("200.00"));
        assertThat(response.getNewSubtotal()).isEqualByComparingTo(new BigDecimal("800.00"));
    }

    @Test
    @DisplayName("Should reject coupon when subtotal is below minimum order amount")
    void testCouponRejectionBelowMinOrder() {
        when(couponRepository.findByCodeIgnoreCase("FESTIVE20")).thenReturn(Optional.of(activePercentageCoupon));

        assertThatThrownBy(() -> couponService.validateCoupon(testUser, "FESTIVE20", new BigDecimal("400.00")))
                .isInstanceOf(InvalidCouponException.class)
                .hasMessageContaining("Minimum order amount");
    }

    @Test
    @DisplayName("Should reject expired coupon")
    void testExpiredCouponRejection() {
        activePercentageCoupon.setEndDate(LocalDateTime.now().minusDays(1));
        when(couponRepository.findByCodeIgnoreCase("FESTIVE20")).thenReturn(Optional.of(activePercentageCoupon));

        assertThatThrownBy(() -> couponService.validateCoupon(testUser, "FESTIVE20", new BigDecimal("1000.00")))
                .isInstanceOf(InvalidCouponException.class)
                .hasMessageContaining("expired");
    }

    @Test
    @DisplayName("Should reject inactive coupon")
    void testInactiveCouponRejection() {
        activePercentageCoupon.setActive(false);
        when(couponRepository.findByCodeIgnoreCase("FESTIVE20")).thenReturn(Optional.of(activePercentageCoupon));

        assertThatThrownBy(() -> couponService.validateCoupon(testUser, "FESTIVE20", new BigDecimal("1000.00")))
                .isInstanceOf(InvalidCouponException.class)
                .hasMessageContaining("no longer active");
    }

    @Test
    @DisplayName("Should reject coupon when usage limit is reached")
    void testUsageLimitReachedRejection() {
        activePercentageCoupon.setUsedCount(100);
        when(couponRepository.findByCodeIgnoreCase("FESTIVE20")).thenReturn(Optional.of(activePercentageCoupon));

        assertThatThrownBy(() -> couponService.validateCoupon(testUser, "FESTIVE20", new BigDecimal("1000.00")))
                .isInstanceOf(InvalidCouponException.class)
                .hasMessageContaining("usage limit has been reached");
    }
}
