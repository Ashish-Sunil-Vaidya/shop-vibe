package com.ecommerce.shopvibe.admin.service;

import com.ecommerce.shopvibe.admin.dto.AdminUserDto;
import com.ecommerce.shopvibe.admin.dto.DashboardStatsResponse;
import com.ecommerce.shopvibe.catalog.model.Category;
import com.ecommerce.shopvibe.catalog.model.Product;
import com.ecommerce.shopvibe.catalog.model.ProductVariant;
import com.ecommerce.shopvibe.catalog.repository.CategoryRepository;
import com.ecommerce.shopvibe.catalog.repository.ProductRepository;
import com.ecommerce.shopvibe.catalog.repository.ProductVariantRepository;
import com.ecommerce.shopvibe.common.exception.ResourceNotFoundException;
import com.ecommerce.shopvibe.order.dto.OrderDto;
import com.ecommerce.shopvibe.order.model.Order;
import com.ecommerce.shopvibe.order.model.OrderStatus;
import com.ecommerce.shopvibe.order.model.PaymentStatus;
import com.ecommerce.shopvibe.order.repository.OrderRepository;
import com.ecommerce.shopvibe.user.model.Role;
import com.ecommerce.shopvibe.user.model.User;
import com.ecommerce.shopvibe.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final ProductVariantRepository productVariantRepository;
    private final CategoryRepository categoryRepository;

    public AdminService(UserRepository userRepository,
                        OrderRepository orderRepository,
                        ProductRepository productRepository,
                        ProductVariantRepository productVariantRepository,
                        CategoryRepository categoryRepository) {
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.productVariantRepository = productVariantRepository;
        this.categoryRepository = categoryRepository;
    }

    @Transactional(readOnly = true)
    public DashboardStatsResponse getDashboardStats() {
        List<Order> allOrders = orderRepository.findAll();

        BigDecimal totalRevenue = allOrders.stream()
                .filter(o -> o.getPaymentStatus() == PaymentStatus.PAID)
                .map(Order::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long totalOrdersCount = allOrders.size();

        long pendingOrdersCount = allOrders.stream()
                .filter(o -> o.getStatus() == OrderStatus.CONFIRMED || o.getStatus() == OrderStatus.PROCESSING)
                .count();

        long totalCustomers = userRepository.findAll().stream()
                .filter(u -> u.getRole() == Role.CUSTOMER)
                .count();

        long totalProducts = productRepository.count();

        long lowStockCount = productVariantRepository.findAll().stream()
                .filter(v -> v.getStockQuantity() <= 5)
                .count();

        return new DashboardStatsResponse(
                totalRevenue,
                totalOrdersCount,
                totalCustomers,
                totalProducts,
                lowStockCount,
                pendingOrdersCount
        );
    }

    @Transactional(readOnly = true)
    public List<AdminUserDto> getAllUsers() {
        return userRepository.findAll().stream()
                .map(AdminUserDto::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional
    public AdminUserDto updateUserRole(Long userId, Role newRole) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));

        user.setRole(newRole);
        User saved = userRepository.save(user);
        return AdminUserDto.fromEntity(saved);
    }

    @Transactional(readOnly = true)
    public List<OrderDto> getAllOrders(OrderStatus status) {
        List<Order> orders = orderRepository.findAll();
        if (status != null) {
            orders = orders.stream()
                    .filter(o -> o.getStatus() == status)
                    .collect(Collectors.toList());
        }
        return orders.stream()
                .map(OrderDto::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional
    public Category createCategory(String name, String description, String imageUrl) {
        String slug = name.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "") + "-" + (System.currentTimeMillis() % 10000);

        Category category = new Category(name, slug, description, imageUrl);
        return categoryRepository.save(category);
    }
}
