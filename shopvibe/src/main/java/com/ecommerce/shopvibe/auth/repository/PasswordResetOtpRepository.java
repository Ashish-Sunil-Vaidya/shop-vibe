package com.ecommerce.shopvibe.auth.repository;

import com.ecommerce.shopvibe.auth.model.PasswordResetOtp;
import com.ecommerce.shopvibe.user.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

@Repository
public interface PasswordResetOtpRepository extends JpaRepository<PasswordResetOtp, Long> {

    Optional<PasswordResetOtp> findTopByUserOrderByCreatedAtDesc(User user);

    @Modifying
    @Query("UPDATE PasswordResetOtp o SET o.used = true, o.usedAt = :now WHERE o.user = :user AND o.used = false")
    int invalidateAllActiveOtpsForUser(@Param("user") User user, @Param("now") Instant now);
}
