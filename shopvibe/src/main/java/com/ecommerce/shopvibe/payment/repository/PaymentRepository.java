package com.ecommerce.shopvibe.payment.repository;

import com.ecommerce.shopvibe.order.model.Order;
import com.ecommerce.shopvibe.payment.model.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByGatewayPaymentId(String gatewayPaymentId);

    Optional<Payment> findByIdempotencyKey(String idempotencyKey);

    Optional<Payment> findByGatewayOrderId(String gatewayOrderId);

    List<Payment> findByOrderOrderByCreatedAtDesc(Order order);

    Optional<Payment> findFirstByOrderAndStatus(Order order, String status);
}
