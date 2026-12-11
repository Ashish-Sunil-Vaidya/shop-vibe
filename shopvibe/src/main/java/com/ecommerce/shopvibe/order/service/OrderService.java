package com.ecommerce.shopvibe.order.service;

import com.ecommerce.shopvibe.catalog.model.Product;
import com.ecommerce.shopvibe.catalog.model.ProductVariant;
import com.ecommerce.shopvibe.catalog.repository.ProductRepository;
import com.ecommerce.shopvibe.catalog.repository.ProductVariantRepository;
import com.ecommerce.shopvibe.common.exception.ResourceNotFoundException;
import com.ecommerce.shopvibe.order.dto.OrderDto;
import com.ecommerce.shopvibe.order.model.*;
import com.ecommerce.shopvibe.order.repository.OrderRepository;
import com.ecommerce.shopvibe.order.repository.OrderStatusHistoryRepository;
import com.ecommerce.shopvibe.payment.model.Payment;
import com.ecommerce.shopvibe.payment.repository.PaymentRepository;
import com.ecommerce.shopvibe.user.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderStatusHistoryRepository orderStatusHistoryRepository;
    private final ProductRepository productRepository;
    private final ProductVariantRepository productVariantRepository;
    private final PaymentRepository paymentRepository;
    private final com.ecommerce.shopvibe.email.service.EmailService emailService;

    public OrderService(OrderRepository orderRepository,
                        OrderStatusHistoryRepository orderStatusHistoryRepository,
                        ProductRepository productRepository,
                        ProductVariantRepository productVariantRepository,
                        PaymentRepository paymentRepository,
                        com.ecommerce.shopvibe.email.service.EmailService emailService) {
        this.orderRepository = orderRepository;
        this.orderStatusHistoryRepository = orderStatusHistoryRepository;
        this.productRepository = productRepository;
        this.productVariantRepository = productVariantRepository;
        this.paymentRepository = paymentRepository;
        this.emailService = emailService;
    }

    @Transactional(readOnly = true)
    public List<OrderDto> getUserOrders(User user) {
        return orderRepository.findByUserOrderByCreatedAtDesc(user).stream()
                .map(OrderDto::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Page<OrderDto> getUserOrdersPaged(User user, Pageable pageable) {
        return orderRepository.findByUserOrderByCreatedAtDesc(user, pageable)
                .map(OrderDto::fromEntity);
    }

    @Transactional(readOnly = true)
    public OrderDto getOrderByOrderNumber(User user, String orderNumber) {
        Order order = orderRepository.findByOrderNumberAndUser(orderNumber, user)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderNumber));
        return OrderDto.fromEntity(order);
    }

    /**
     * Cancels an order if it is in PENDING or CONFIRMED state.
     * Restores reserved inventory with pessimistic lock and initiates refund if paid.
     */
    @Transactional
    public OrderDto cancelOrder(User user, String orderNumber, String reason) {
        Order order = orderRepository.findByOrderNumberAndUser(orderNumber, user)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderNumber));

        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new IllegalStateException("Order #" + orderNumber + " is already cancelled.");
        }

        if (order.getStatus() != OrderStatus.PENDING && order.getStatus() != OrderStatus.CONFIRMED) {
            throw new IllegalStateException("Order #" + orderNumber + " cannot be cancelled as it is already " + order.getStatus() + ".");
        }

        // 1. Mark Order as CANCELLED
        order.setStatus(OrderStatus.CANCELLED);

        // 2. Restore Inventory with Pessimistic Locking
        for (OrderItem item : order.getItems()) {
            if (item.getVariant() != null) {
                Long variantId = item.getVariant().getId();
                ProductVariant variant = productVariantRepository.findByIdWithPessimisticLock(variantId).orElse(null);
                if (variant != null) {
                    variant.setStockQuantity(variant.getStockQuantity() + item.getQuantity());
                    productVariantRepository.save(variant);
                }
            } else if (item.getProduct() != null) {
                Long productId = item.getProduct().getId();
                Product product = productRepository.findByIdWithPessimisticLock(productId).orElse(null);
                if (product != null && !product.getVariants().isEmpty()) {
                    ProductVariant defaultVariant = productVariantRepository.findByIdWithPessimisticLock(product.getVariants().get(0).getId()).orElse(null);
                    if (defaultVariant != null) {
                        defaultVariant.setStockQuantity(defaultVariant.getStockQuantity() + item.getQuantity());
                        productVariantRepository.save(defaultVariant);
                    }
                }
            }
        }

        // 3. Handle Refund if Order was already Paid
        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            order.setPaymentStatus(PaymentStatus.REFUNDED);
            List<Payment> payments = paymentRepository.findByOrderOrderByCreatedAtDesc(order);
            for (Payment p : payments) {
                if ("SUCCESS".equalsIgnoreCase(p.getStatus())) {
                    p.setStatus("REFUNDED");
                    paymentRepository.save(p);
                }
            }
            OrderStatusHistory refundHistory = new OrderStatusHistory(
                    order,
                    OrderStatus.REFUNDED,
                    "Automatic refund of ₹" + order.getTotalAmount() + " initiated to original payment method."
            );
            orderStatusHistoryRepository.save(refundHistory);
        }

        // 4. Record in OrderStatusHistory
        String cancelNote = (reason != null && !reason.isBlank()) ? reason : "Customer cancelled order";
        OrderStatusHistory cancelHistory = new OrderStatusHistory(
                order,
                OrderStatus.CANCELLED,
                "Order cancelled by customer. Reason: " + cancelNote + ". Inventory quantities restored."
        );
        orderStatusHistoryRepository.save(cancelHistory);

        Order saved = orderRepository.save(order);

        try {
            emailService.sendOrderCancellationEmail(saved, cancelNote);
        } catch (Exception ignored) {}

        return OrderDto.fromEntity(saved);
    }

    /**
     * Progresses order status through the delivery lifecycle:
     * CONFIRMED -> PROCESSING -> SHIPPED -> OUT_FOR_DELIVERY -> DELIVERED
     */
    @Transactional
    public OrderDto updateOrderStatus(String orderNumber, OrderStatus newStatus, String comment) {
        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderNumber));

        order.setStatus(newStatus);
        Order saved = orderRepository.save(order);

        String note = (comment != null && !comment.isBlank()) ? comment : "Order status updated to " + newStatus;
        OrderStatusHistory history = new OrderStatusHistory(order, newStatus, note);
        orderStatusHistoryRepository.save(history);

        return OrderDto.fromEntity(saved);
    }
}
