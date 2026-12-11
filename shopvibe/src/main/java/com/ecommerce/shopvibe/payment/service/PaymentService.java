package com.ecommerce.shopvibe.payment.service;

import com.ecommerce.shopvibe.common.exception.ResourceNotFoundException;
import com.ecommerce.shopvibe.order.model.Order;
import com.ecommerce.shopvibe.order.model.OrderStatus;
import com.ecommerce.shopvibe.order.model.OrderStatusHistory;
import com.ecommerce.shopvibe.order.model.PaymentStatus;
import com.ecommerce.shopvibe.order.repository.OrderRepository;
import com.ecommerce.shopvibe.order.repository.OrderStatusHistoryRepository;
import com.ecommerce.shopvibe.payment.dto.*;
import com.ecommerce.shopvibe.payment.model.Payment;
import com.ecommerce.shopvibe.payment.repository.PaymentRepository;
import com.ecommerce.shopvibe.user.model.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final OrderStatusHistoryRepository orderStatusHistoryRepository;

    @Value("${razorpay.key.id:rzp_test_shopvibe2026}")
    private String razorpayKeyId;

    @Value("${razorpay.key.secret:sandbox_secret_shopvibe_secret_key_123}")
    private String razorpayKeySecret;

    @Value("${razorpay.currency:INR}")
    private String currency;

    @Value("${razorpay.company.name:ShopVibe India}")
    private String companyName;

    public PaymentService(PaymentRepository paymentRepository,
                          OrderRepository orderRepository,
                          OrderStatusHistoryRepository orderStatusHistoryRepository) {
        this.paymentRepository = paymentRepository;
        this.orderRepository = orderRepository;
        this.orderStatusHistoryRepository = orderStatusHistoryRepository;
    }

    @Transactional
    public PaymentOrderResponse createPaymentOrder(User user, String orderNumber) {
        Order order = orderRepository.findByOrderNumberAndUser(orderNumber, user)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderNumber));

        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            throw new IllegalStateException("Order #" + orderNumber + " is already paid.");
        }

        // Generate sandbox gateway order reference
        String gatewayOrderId = "order_sbx_" + order.getOrderNumber().replace("-", "") + "_" + (System.currentTimeMillis() % 1000000);

        // Check if pending payment already exists
        Payment payment = paymentRepository.findFirstByOrderAndStatus(order, "PENDING")
                .orElseGet(() -> {
                    Payment p = new Payment();
                    p.setOrder(order);
                    p.setUser(user);
                    p.setGateway("RAZORPAY");
                    p.setAmount(order.getTotalAmount());
                    p.setCurrency(currency);
                    p.setStatus("PENDING");
                    return p;
                });

        payment.setGatewayOrderId(gatewayOrderId);
        paymentRepository.save(payment);

        return new PaymentOrderResponse(
                order.getOrderNumber(),
                gatewayOrderId,
                razorpayKeyId,
                order.getTotalAmount(),
                currency,
                companyName,
                order.getShippingFullName(),
                user.getEmail(),
                order.getShippingPhone()
        );
    }

    @Transactional
    public PaymentVerificationResponse verifyPayment(User user, PaymentVerificationRequest request) {
        // 1. Idempotency Check by idempotencyKey
        if (request.getIdempotencyKey() != null && !request.getIdempotencyKey().isBlank()) {
            Optional<Payment> existingPayment = paymentRepository.findByIdempotencyKey(request.getIdempotencyKey());
            if (existingPayment.isPresent() && "SUCCESS".equalsIgnoreCase(existingPayment.get().getStatus())) {
                Payment p = existingPayment.get();
                return new PaymentVerificationResponse(
                        true,
                        p.getGatewayPaymentId(),
                        request.getOrderNumber(),
                        "PAID",
                        p.getAmount(),
                        "Payment verified (Idempotent response - already processed)"
                );
            }
        }

        Order order = orderRepository.findByOrderNumberAndUser(request.getOrderNumber(), user)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + request.getOrderNumber()));

        // 2. Idempotency Check by Order payment status
        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            return new PaymentVerificationResponse(
                    true,
                    request.getRazorpayPaymentId(),
                    order.getOrderNumber(),
                    "PAID",
                    order.getTotalAmount(),
                    "Order #" + order.getOrderNumber() + " is already marked as PAID"
            );
        }

        // 3. Cryptographic Signature Verification or Sandbox Simulation Check
        boolean isValidSignature = verifySignature(
                request.getRazorpayOrderId(),
                request.getRazorpayPaymentId(),
                request.getRazorpaySignature()
        );

        if (!isValidSignature) {
            throw new IllegalArgumentException("Invalid payment signature verification failed.");
        }

        // 4. Record Payment Entity
        Payment payment = paymentRepository.findFirstByOrderAndStatus(order, "PENDING")
                .orElseGet(() -> {
                    Payment p = new Payment();
                    p.setOrder(order);
                    p.setUser(user);
                    return p;
                });

        String gateway = request.getGateway() != null ? request.getGateway() : "RAZORPAY";
        payment.setGateway(gateway);
        payment.setGatewayOrderId(request.getRazorpayOrderId());
        payment.setGatewayPaymentId(request.getRazorpayPaymentId());
        payment.setGatewaySignature(request.getRazorpaySignature());
        payment.setAmount(order.getTotalAmount());
        payment.setCurrency(currency);
        payment.setStatus("SUCCESS");
        payment.setIdempotencyKey(request.getIdempotencyKey());
        payment.setFailureReason(null);
        Payment savedPayment = paymentRepository.save(payment);

        // 5. Update Order Status
        order.setPaymentStatus(PaymentStatus.PAID);
        if (order.getStatus() == OrderStatus.PENDING) {
            order.setStatus(OrderStatus.CONFIRMED);
        }
        orderRepository.save(order);

        // 6. Record in OrderStatusHistory
        OrderStatusHistory history = new OrderStatusHistory(
                order,
                order.getStatus(),
                "Payment successfully verified via " + gateway + " (Payment ID: " + request.getRazorpayPaymentId() + ")"
        );
        orderStatusHistoryRepository.save(history);

        return new PaymentVerificationResponse(
                true,
                savedPayment.getGatewayPaymentId(),
                order.getOrderNumber(),
                "PAID",
                savedPayment.getAmount(),
                "Payment successfully verified and confirmed!"
        );
    }

    @Transactional
    public void recordPaymentFailure(User user, PaymentFailureRequest request) {
        Order order = orderRepository.findByOrderNumberAndUser(request.getOrderNumber(), user)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + request.getOrderNumber()));

        Payment payment = paymentRepository.findFirstByOrderAndStatus(order, "PENDING")
                .orElseGet(() -> {
                    Payment p = new Payment();
                    p.setOrder(order);
                    p.setUser(user);
                    p.setGateway("RAZORPAY");
                    p.setAmount(order.getTotalAmount());
                    p.setCurrency(currency);
                    return p;
                });

        payment.setStatus("FAILED");
        payment.setFailureReason(request.getFailureReason() != null ? request.getFailureReason() : "Payment cancelled by user");
        paymentRepository.save(payment);

        order.setPaymentStatus(PaymentStatus.FAILED);
        orderRepository.save(order);

        OrderStatusHistory history = new OrderStatusHistory(
                order,
                order.getStatus(),
                "Payment failed: " + payment.getFailureReason()
        );
        orderStatusHistoryRepository.save(history);
    }

    @Transactional(readOnly = true)
    public List<PaymentDto> getOrderPayments(User user, String orderNumber) {
        Order order = orderRepository.findByOrderNumberAndUser(orderNumber, user)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderNumber));
        return paymentRepository.findByOrderOrderByCreatedAtDesc(order).stream()
                .map(PaymentDto::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Verifies the Razorpay HMAC SHA-256 signature.
     * In Sandbox Simulator mode, also validates mock simulator signatures.
     */
    public boolean verifySignature(String orderId, String paymentId, String signature) {
        if (signature == null || signature.isBlank()) {
            return false;
        }

        // Allow sandbox simulator tokens
        if ("sandbox_signature".equalsIgnoreCase(signature) || signature.startsWith("sig_sandbox_")) {
            return true;
        }

        if (orderId == null || paymentId == null) {
            return false;
        }

        try {
            String payload = orderId + "|" + paymentId;
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKeySpec = new SecretKeySpec(razorpayKeySecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(secretKeySpec);
            byte[] hash = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));

            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            String calculatedSignature = hexString.toString();
            return MessageDigest.isEqual(calculatedSignature.getBytes(StandardCharsets.UTF_8), signature.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            return false;
        }
    }
}
