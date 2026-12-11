package com.ecommerce.shopvibe.order.service;

import com.ecommerce.shopvibe.address.model.Address;
import com.ecommerce.shopvibe.address.repository.AddressRepository;
import com.ecommerce.shopvibe.cart.model.Cart;
import com.ecommerce.shopvibe.cart.model.CartItem;
import com.ecommerce.shopvibe.cart.repository.CartItemRepository;
import com.ecommerce.shopvibe.cart.repository.CartRepository;
import com.ecommerce.shopvibe.catalog.model.Product;
import com.ecommerce.shopvibe.catalog.model.ProductImage;
import com.ecommerce.shopvibe.catalog.model.ProductStatus;
import com.ecommerce.shopvibe.catalog.model.ProductVariant;
import com.ecommerce.shopvibe.catalog.repository.ProductRepository;
import com.ecommerce.shopvibe.catalog.repository.ProductVariantRepository;
import com.ecommerce.shopvibe.common.exception.BadRequestException;
import com.ecommerce.shopvibe.common.exception.InvalidCouponException;
import com.ecommerce.shopvibe.common.exception.OutOfStockException;
import com.ecommerce.shopvibe.common.exception.ResourceNotFoundException;
import com.ecommerce.shopvibe.coupon.dto.CouponValidationResponse;
import com.ecommerce.shopvibe.coupon.model.Coupon;
import com.ecommerce.shopvibe.coupon.repository.CouponRepository;
import com.ecommerce.shopvibe.coupon.service.CouponService;
import com.ecommerce.shopvibe.order.dto.CheckoutPreviewRequest;
import com.ecommerce.shopvibe.order.dto.CheckoutPreviewResponse;
import com.ecommerce.shopvibe.order.dto.CheckoutRequest;
import com.ecommerce.shopvibe.order.dto.OrderDto;
import com.ecommerce.shopvibe.order.model.*;
import com.ecommerce.shopvibe.order.repository.OrderRepository;
import com.ecommerce.shopvibe.user.model.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Service
public class CheckoutService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final AddressRepository addressRepository;
    private final ProductRepository productRepository;
    private final ProductVariantRepository productVariantRepository;
    private final CouponRepository couponRepository;
    private final CouponService couponService;
    private final OrderRepository orderRepository;
    private final com.ecommerce.shopvibe.notification.service.NotificationService notificationService;
    private final com.ecommerce.shopvibe.email.service.EmailService emailService;

    private static final BigDecimal TAX_RATE = new BigDecimal("0.18"); // 18% GST
    private static final BigDecimal FREE_SHIPPING_THRESHOLD = new BigDecimal("499.00");
    private static final BigDecimal STANDARD_SHIPPING_COST = new BigDecimal("99.00");
    private static final BigDecimal EXPRESS_SHIPPING_COST = new BigDecimal("199.00");

    public CheckoutService(
            CartRepository cartRepository,
            CartItemRepository cartItemRepository,
            AddressRepository addressRepository,
            ProductRepository productRepository,
            ProductVariantRepository productVariantRepository,
            CouponRepository couponRepository,
            CouponService couponService,
            OrderRepository orderRepository,
            com.ecommerce.shopvibe.notification.service.NotificationService notificationService,
            com.ecommerce.shopvibe.email.service.EmailService emailService
    ) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.addressRepository = addressRepository;
        this.productRepository = productRepository;
        this.productVariantRepository = productVariantRepository;
        this.couponRepository = couponRepository;
        this.couponService = couponService;
        this.orderRepository = orderRepository;
        this.notificationService = notificationService;
        this.emailService = emailService;
    }

    @Transactional(readOnly = true)
    public CheckoutPreviewResponse previewCheckout(User user, CheckoutPreviewRequest request) {
        Cart cart = cartRepository.findWithItemsByUser(user)
                .orElseThrow(() -> new BadRequestException("Your cart is empty"));

        if (cart.getItems() == null || cart.getItems().isEmpty()) {
            throw new BadRequestException("Your cart is empty");
        }

        BigDecimal subtotal = BigDecimal.ZERO;
        int totalQuantity = 0;

        for (CartItem item : cart.getItems()) {
            subtotal = subtotal.add(item.getSubtotal());
            totalQuantity += item.getQuantity();
        }

        DeliveryMethod deliveryMethod = request.getDeliveryMethod() != null ? request.getDeliveryMethod() : DeliveryMethod.STANDARD;
        BigDecimal shippingCost = calculateShipping(subtotal, deliveryMethod);

        BigDecimal discountAmount = BigDecimal.ZERO;
        boolean couponApplied = false;
        String couponCode = null;
        String discountMessage = null;

        if (request.getCouponCode() != null && !request.getCouponCode().trim().isEmpty()) {
            CouponValidationResponse couponRes = couponService.validateCoupon(user, request.getCouponCode(), subtotal);
            if (couponRes.isValid()) {
                couponApplied = true;
                couponCode = couponRes.getCode();
                discountAmount = couponRes.getDiscountAmount();
                discountMessage = couponRes.getMessage();
            }
        }

        BigDecimal taxableAmount = subtotal.subtract(discountAmount).max(BigDecimal.ZERO);
        BigDecimal tax = taxableAmount.multiply(TAX_RATE).setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = taxableAmount.add(shippingCost).add(tax);

        CheckoutPreviewResponse response = new CheckoutPreviewResponse();
        response.setSubtotal(subtotal);
        response.setDiscountAmount(discountAmount);
        response.setTaxAmount(tax);
        response.setShippingCost(shippingCost);
        response.setTotal(total);
        response.setCouponApplied(couponApplied);
        response.setCouponCode(couponCode);
        response.setDiscountMessage(discountMessage);
        response.setItemCount(totalQuantity);
        response.setDeliveryMethod(deliveryMethod);

        return response;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public OrderDto placeOrder(User user, CheckoutRequest request) {
        // 1. Fetch Cart
        Cart cart = cartRepository.findWithItemsByUser(user)
                .orElseThrow(() -> new BadRequestException("Cannot place order with an empty cart"));

        if (cart.getItems() == null || cart.getItems().isEmpty()) {
            throw new BadRequestException("Cannot place order with an empty cart");
        }

        // 2. Fetch Shipping Address
        Address address = addressRepository.findByIdAndUser(request.getAddressId(), user)
                .orElseThrow(() -> new ResourceNotFoundException("Selected delivery address not found"));

        // 3. Process items with pessimistic locking & inventory validation
        Order order = new Order();
        order.setUser(user);
        order.setPaymentMethod(request.getPaymentMethod());
        order.setPaymentStatus(PaymentStatus.PENDING);
        order.setStatus(OrderStatus.CONFIRMED);
        order.setDeliveryMethod(request.getDeliveryMethod() != null ? request.getDeliveryMethod() : DeliveryMethod.STANDARD);
        order.setOrderNotes(request.getOrderNotes());

        // Snapshot address
        order.setShippingFullName(address.getFullName());
        order.setShippingPhone(address.getPhone());
        order.setShippingStreetAddress(address.getStreetAddress());
        order.setShippingCity(address.getCity());
        order.setShippingState(address.getState());
        order.setShippingPostalCode(address.getPostalCode());
        order.setShippingCountry(address.getCountry());

        BigDecimal subtotal = BigDecimal.ZERO;

        for (CartItem cartItem : cart.getItems()) {
            // Pessimistic lock product
            Product product = productRepository.findByIdWithPessimisticLock(cartItem.getProduct().getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + cartItem.getProduct().getId()));

            if (product.getStatus() != ProductStatus.PUBLISHED) {
                throw new BadRequestException("Product '" + product.getName() + "' is currently unavailable");
            }

            ProductVariant variant = null;
            BigDecimal unitPrice;
            String variantTitle = null;
            String productSku;

            if (cartItem.getVariant() != null) {
                // Pessimistic lock variant
                variant = productVariantRepository.findByIdWithPessimisticLock(cartItem.getVariant().getId())
                        .orElseThrow(() -> new ResourceNotFoundException("Product variant not found"));

                if (variant.getStockQuantity() < cartItem.getQuantity()) {
                    throw new OutOfStockException("Insufficient stock for '" + product.getName() + " (" + variant.getTitle() + ")'. Available: " + variant.getStockQuantity());
                }

                // Deduct stock from variant
                variant.setStockQuantity(variant.getStockQuantity() - cartItem.getQuantity());
                productVariantRepository.save(variant);

                unitPrice = variant.getPrice();
                variantTitle = variant.getTitle();
                productSku = variant.getSku();
            } else {
                // No specific variant selected: use product effective price and deduct from default inventory
                if (!product.getVariants().isEmpty()) {
                    variant = productVariantRepository.findByIdWithPessimisticLock(product.getVariants().get(0).getId())
                            .orElseThrow(() -> new ResourceNotFoundException("Product variant not found"));

                    if (variant.getStockQuantity() < cartItem.getQuantity()) {
                        throw new OutOfStockException("Insufficient stock for '" + product.getName() + "'. Available: " + variant.getStockQuantity());
                    }

                    variant.setStockQuantity(variant.getStockQuantity() - cartItem.getQuantity());
                    productVariantRepository.save(variant);
                    productSku = variant.getSku();
                } else {
                    productSku = product.getSlug();
                }

                unitPrice = product.getEffectivePrice();
            }

            BigDecimal itemSubtotal = unitPrice.multiply(BigDecimal.valueOf(cartItem.getQuantity()));
            subtotal = subtotal.add(itemSubtotal);

            // Snapshot primary image URL
            String imageUrl = product.getPrimaryImageUrl();

            OrderItem orderItem = new OrderItem(
                    product,
                    variant,
                    product.getName(),
                    variantTitle,
                    productSku,
                    imageUrl,
                    unitPrice,
                    cartItem.getQuantity(),
                    itemSubtotal
            );

            order.addItem(orderItem);
        }

        // 4. Calculate Shipping
        BigDecimal shippingCost = calculateShipping(subtotal, order.getDeliveryMethod());

        // 5. Calculate Coupon Discount & Record Usage
        BigDecimal discountAmount = BigDecimal.ZERO;
        Coupon appliedCoupon = null;

        if (request.getCouponCode() != null && !request.getCouponCode().trim().isEmpty()) {
            CouponValidationResponse couponRes = couponService.validateCoupon(user, request.getCouponCode(), subtotal);
            if (couponRes.isValid()) {
                discountAmount = couponRes.getDiscountAmount();
                appliedCoupon = couponRepository.findByCodeIgnoreCase(request.getCouponCode().trim()).orElse(null);
                order.setCouponId(appliedCoupon != null ? appliedCoupon.getId() : null);
                order.setCouponCode(couponRes.getCode());
            }
        }

        // 6. Calculate Tax & Total
        BigDecimal taxableAmount = subtotal.subtract(discountAmount).max(BigDecimal.ZERO);
        BigDecimal tax = taxableAmount.multiply(TAX_RATE).setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = taxableAmount.add(shippingCost).add(tax);

        order.setSubtotal(subtotal);
        order.setDiscountAmount(discountAmount);
        order.setShippingAmount(shippingCost);
        order.setTaxAmount(tax);
        order.setTotalAmount(total);

        // 7. Generate unique order number
        order.setOrderNumber(generateOrderNumber());

        // 8. Add Status History entry
        OrderStatusHistory initialHistory = new OrderStatusHistory(
                OrderStatus.CONFIRMED,
                "Order placed successfully via " + order.getPaymentMethod()
        );
        order.addStatusHistory(initialHistory);

        // 9. Save Order
        Order savedOrder = orderRepository.save(order);

        // 10. Record coupon usage if applied
        if (appliedCoupon != null) {
            couponService.recordCouponUsage(appliedCoupon, user, savedOrder.getId(), discountAmount);
        }

        // 11. Clear Cart
        cartItemRepository.deleteAll(cart.getItems());
        cart.getItems().clear();
        cartRepository.save(cart);

        // 12. Send in-app notification & transactional confirmation email
        try {
            notificationService.sendNotification(
                    user,
                    "Order Placed Successfully",
                    "Your order #" + savedOrder.getOrderNumber() + " for ₹" + savedOrder.getTotalAmount() + " has been placed. We're processing it!",
                    com.ecommerce.shopvibe.notification.model.NotificationType.ORDER_STATUS,
                    savedOrder.getOrderNumber()
            );
            emailService.sendOrderConfirmationEmail(savedOrder);
        } catch (Exception ignored) {}

        return OrderDto.fromEntity(savedOrder);
    }

    private BigDecimal calculateShipping(BigDecimal subtotal, DeliveryMethod deliveryMethod) {
        if (deliveryMethod == DeliveryMethod.EXPRESS) {
            return EXPRESS_SHIPPING_COST;
        }
        if (subtotal.compareTo(FREE_SHIPPING_THRESHOLD) >= 0) {
            return BigDecimal.ZERO;
        }
        return STANDARD_SHIPPING_COST;
    }

    private String generateOrderNumber() {
        String datePart = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String randomPart = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return "ORD-" + datePart + "-" + randomPart;
    }
}
