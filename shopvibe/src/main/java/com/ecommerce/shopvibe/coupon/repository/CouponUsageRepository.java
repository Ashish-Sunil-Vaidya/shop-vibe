package com.ecommerce.shopvibe.coupon.repository;

import com.ecommerce.shopvibe.coupon.model.Coupon;
import com.ecommerce.shopvibe.coupon.model.CouponUsage;
import com.ecommerce.shopvibe.user.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CouponUsageRepository extends JpaRepository<CouponUsage, Long> {

    long countByCouponAndUser(Coupon coupon, User user);

    List<CouponUsage> findByUserOrderByUsedAtDesc(User user);
}
