package com.ecommerce.shopvibe.seller.service;

import com.ecommerce.shopvibe.catalog.model.*;
import com.ecommerce.shopvibe.catalog.repository.*;
import com.ecommerce.shopvibe.common.exception.ResourceNotFoundException;
import com.ecommerce.shopvibe.order.dto.OrderDto;
import com.ecommerce.shopvibe.order.model.Order;
import com.ecommerce.shopvibe.order.model.OrderStatus;
import com.ecommerce.shopvibe.order.model.OrderStatusHistory;
import com.ecommerce.shopvibe.order.repository.OrderRepository;
import com.ecommerce.shopvibe.order.repository.OrderStatusHistoryRepository;
import com.ecommerce.shopvibe.seller.dto.InventoryUpdateRequest;
import com.ecommerce.shopvibe.seller.dto.SellerProductRequest;
import com.ecommerce.shopvibe.seller.dto.SellerProductResponse;
import com.ecommerce.shopvibe.user.model.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
public class SellerService {

    private final ProductRepository productRepository;
    private final ProductVariantRepository productVariantRepository;
    private final CategoryRepository categoryRepository;
    private final BrandRepository brandRepository;
    private final OrderRepository orderRepository;
    private final OrderStatusHistoryRepository orderStatusHistoryRepository;
    private final com.ecommerce.shopvibe.notification.service.NotificationService notificationService;
    private final com.ecommerce.shopvibe.email.service.EmailService emailService;

    public SellerService(ProductRepository productRepository,
                         ProductVariantRepository productVariantRepository,
                         CategoryRepository categoryRepository,
                         BrandRepository brandRepository,
                         OrderRepository orderRepository,
                         OrderStatusHistoryRepository orderStatusHistoryRepository,
                         com.ecommerce.shopvibe.notification.service.NotificationService notificationService,
                         com.ecommerce.shopvibe.email.service.EmailService emailService) {
        this.productRepository = productRepository;
        this.productVariantRepository = productVariantRepository;
        this.categoryRepository = categoryRepository;
        this.brandRepository = brandRepository;
        this.orderRepository = orderRepository;
        this.orderStatusHistoryRepository = orderStatusHistoryRepository;
        this.notificationService = notificationService;
        this.emailService = emailService;
    }

    @Transactional(readOnly = true)
    public List<SellerProductResponse> getSellerProducts() {
        return productRepository.findAll().stream()
                .map(SellerProductResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional
    public SellerProductResponse createProduct(User seller, SellerProductRequest request) {
        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with ID: " + request.getCategoryId()));

        Brand brand = null;
        if (request.getBrandId() != null) {
            brand = brandRepository.findById(request.getBrandId()).orElse(null);
        }

        // Generate slug
        String baseSlug = request.getName().toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
        String slug = baseSlug + "-" + System.currentTimeMillis() % 100000;

        Product product = new Product();
        product.setName(request.getName());
        product.setSlug(slug);
        product.setDescription(request.getDescription());
        product.setBasePrice(request.getBasePrice());
        product.setDiscountPercentage(request.getDiscountPercentage() != null ? request.getDiscountPercentage() : 0.0);
        product.setStatus(ProductStatus.PUBLISHED);
        product.setCategory(category);
        product.setBrand(brand);

        // Add Variant
        ProductVariant variant = new ProductVariant(
                request.getSku(),
                "Standard",
                request.getBasePrice(),
                request.getStockQuantity()
        );
        product.addVariant(variant);

        // Add Image
        if (request.getImageUrl() != null && !request.getImageUrl().isBlank()) {
            ProductImage image = new ProductImage(request.getImageUrl(), true, 0);
            product.addImage(image);
        }

        Product savedProduct = productRepository.save(product);
        return SellerProductResponse.fromEntity(savedProduct);
    }

    @Transactional
    public SellerProductResponse updateInventory(Long productId, InventoryUpdateRequest request) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with ID: " + productId));

        if (request.getVariantId() != null) {
            ProductVariant variant = productVariantRepository.findByIdWithPessimisticLock(request.getVariantId())
                    .orElseThrow(() -> new ResourceNotFoundException("Variant not found with ID: " + request.getVariantId()));

            int newStock = "ADD".equalsIgnoreCase(request.getOperation())
                    ? variant.getStockQuantity() + request.getStockQuantity()
                    : request.getStockQuantity();

            variant.setStockQuantity(Math.max(0, newStock));
            productVariantRepository.save(variant);
        } else if (!product.getVariants().isEmpty()) {
            ProductVariant variant = productVariantRepository.findByIdWithPessimisticLock(product.getVariants().get(0).getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Default variant not found"));

            int newStock = "ADD".equalsIgnoreCase(request.getOperation())
                    ? variant.getStockQuantity() + request.getStockQuantity()
                    : request.getStockQuantity();

            variant.setStockQuantity(Math.max(0, newStock));
            productVariantRepository.save(variant);
        }

        Product reloaded = productRepository.findById(productId).orElse(product);
        return SellerProductResponse.fromEntity(reloaded);
    }

    @Transactional(readOnly = true)
    public List<OrderDto> getFulfillmentOrders() {
        return orderRepository.findAll().stream()
                .filter(o -> o.getStatus() != OrderStatus.CANCELLED)
                .map(OrderDto::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional
    public OrderDto updateFulfillmentStatus(String orderNumber, OrderStatus newStatus, String comment) {
        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderNumber));

        order.setStatus(newStatus);
        Order saved = orderRepository.save(order);

        String note = (comment != null && !comment.isBlank()) ? comment : "Fulfillment status updated to " + newStatus;
        OrderStatusHistory history = new OrderStatusHistory(order, newStatus, note);
        orderStatusHistoryRepository.save(history);

        try {
            if (order.getUser() != null) {
                notificationService.sendNotification(
                        order.getUser(),
                        "Order " + newStatus,
                        "Your order #" + order.getOrderNumber() + " is now " + newStatus + ". " + note,
                        com.ecommerce.shopvibe.notification.model.NotificationType.ORDER_STATUS,
                        order.getOrderNumber()
                );
                emailService.sendOrderStatusUpdateEmail(order, newStatus, null, null);
            }
        } catch (Exception ignored) {}

        return OrderDto.fromEntity(saved);
    }
}
