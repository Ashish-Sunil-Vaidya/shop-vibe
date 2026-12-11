package com.ecommerce.shopvibe.analytics.service;

import com.ecommerce.shopvibe.analytics.dto.*;
import com.ecommerce.shopvibe.catalog.model.Category;
import com.ecommerce.shopvibe.catalog.model.Product;
import com.ecommerce.shopvibe.catalog.model.ProductVariant;
import com.ecommerce.shopvibe.catalog.repository.CategoryRepository;
import com.ecommerce.shopvibe.catalog.repository.ProductRepository;
import com.ecommerce.shopvibe.order.model.Order;
import com.ecommerce.shopvibe.order.model.OrderItem;
import com.ecommerce.shopvibe.order.model.OrderStatus;
import com.ecommerce.shopvibe.order.repository.OrderItemRepository;
import com.ecommerce.shopvibe.order.repository.OrderRepository;
import com.ecommerce.shopvibe.user.model.Role;
import com.ecommerce.shopvibe.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AnalyticsService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;

    public AnalyticsService(OrderRepository orderRepository,
                            OrderItemRepository orderItemRepository,
                            ProductRepository productRepository,
                            CategoryRepository categoryRepository,
                            UserRepository userRepository) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public AnalyticsOverviewDto getOverview() {
        AnalyticsOverviewDto dto = new AnalyticsOverviewDto();

        List<Order> allOrders = orderRepository.findAll();
        List<Product> allProducts = productRepository.findAll();
        long totalCustomers = userRepository.countByRole(Role.CUSTOMER);

        dto.setTotalOrders(allOrders.size());
        dto.setTotalCustomers(totalCustomers);
        dto.setTotalProducts(allProducts.size());

        // 1. Total revenue & status counts
        BigDecimal totalRevenue = BigDecimal.ZERO;
        long pending = 0;
        long completed = 0;
        Map<String, Long> statusMap = new LinkedHashMap<>();
        for (OrderStatus st : OrderStatus.values()) {
            statusMap.put(st.name(), 0L);
        }

        for (Order o : allOrders) {
            String stName = o.getStatus().name();
            statusMap.put(stName, statusMap.getOrDefault(stName, 0L) + 1);

            if (o.getStatus() != OrderStatus.CANCELLED) {
                totalRevenue = totalRevenue.add(o.getTotalAmount() != null ? o.getTotalAmount() : BigDecimal.ZERO);
            }
            if (o.getStatus() == OrderStatus.DELIVERED) {
                completed++;
            } else if (o.getStatus() == OrderStatus.PENDING || o.getStatus() == OrderStatus.PROCESSING || o.getStatus() == OrderStatus.CONFIRMED) {
                pending++;
            }
        }
        dto.setTotalRevenue(totalRevenue);
        dto.setPendingOrders(pending);
        dto.setCompletedOrders(completed);

        List<StatusCountDto> statusCountList = statusMap.entrySet().stream()
                .map(e -> new StatusCountDto(e.getKey(), e.getValue()))
                .collect(Collectors.toList());
        dto.setOrdersByStatus(statusCountList);

        // 2. Revenue timeline (past 7 days including today)
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        Map<String, DateMetricDto> timelineMap = new LinkedHashMap<>();
        LocalDate today = LocalDate.now();
        for (int i = 6; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            String dStr = d.format(dtf);
            timelineMap.put(dStr, new DateMetricDto(dStr, BigDecimal.ZERO, 0L, 0L));
        }

        for (Order o : allOrders) {
            if (o.getCreatedAt() != null) {
                String oDate = o.getCreatedAt().toLocalDate().format(dtf);
                if (timelineMap.containsKey(oDate)) {
                    DateMetricDto m = timelineMap.get(oDate);
                    m.setOrderCount(m.getOrderCount() + 1);
                    if (o.getStatus() != OrderStatus.CANCELLED && o.getTotalAmount() != null) {
                        m.setRevenue(m.getRevenue().add(o.getTotalAmount()));
                    }
                }
            }
        }
        dto.setRevenueTimeline(new ArrayList<>(timelineMap.values()));

        // 3. Sales by Category
        List<OrderItem> allItems = orderItemRepository.findAll();
        Map<Long, CategorySalesDto> catMap = new HashMap<>();

        for (OrderItem item : allItems) {
            if (item.getOrder() != null && item.getOrder().getStatus() == OrderStatus.CANCELLED) {
                continue;
            }
            Product p = item.getProduct();
            if (p != null && p.getCategory() != null) {
                Category c = p.getCategory();
                CategorySalesDto cs = catMap.computeIfAbsent(c.getId(), id ->
                        new CategorySalesDto(c.getId(), c.getName(), BigDecimal.ZERO, 0L, 0.0)
                );
                cs.setUnitsSold(cs.getUnitsSold() + item.getQuantity());
                cs.setTotalRevenue(cs.getTotalRevenue().add(item.getSubtotal() != null ? item.getSubtotal() : BigDecimal.ZERO));
            }
        }

        BigDecimal catTotalRev = catMap.values().stream()
                .map(CategorySalesDto::getTotalRevenue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<CategorySalesDto> catList = new ArrayList<>(catMap.values());
        for (CategorySalesDto cs : catList) {
            if (catTotalRev.compareTo(BigDecimal.ZERO) > 0) {
                double pct = cs.getTotalRevenue().divide(catTotalRev, 4, RoundingMode.HALF_UP).doubleValue() * 100.0;
                cs.setPercentage(Math.round(pct * 10.0) / 10.0);
            }
        }
        catList.sort((a, b) -> b.getTotalRevenue().compareTo(a.getTotalRevenue()));
        dto.setSalesByCategory(catList);

        // 4. Top selling products
        Map<Long, TopProductDto> prodMap = new HashMap<>();
        for (OrderItem item : allItems) {
            if (item.getOrder() != null && item.getOrder().getStatus() == OrderStatus.CANCELLED) {
                continue;
            }
            Product p = item.getProduct();
            if (p != null) {
                TopProductDto tp = prodMap.computeIfAbsent(p.getId(), id ->
                        new TopProductDto(p.getId(), p.getName(), item.getProductSku(), item.getProductImageUrl(), 0L, BigDecimal.ZERO)
                );
                tp.setUnitsSold(tp.getUnitsSold() + item.getQuantity());
                tp.setTotalRevenue(tp.getTotalRevenue().add(item.getSubtotal() != null ? item.getSubtotal() : BigDecimal.ZERO));
            }
        }
        List<TopProductDto> topList = new ArrayList<>(prodMap.values());
        topList.sort((a, b) -> Long.compare(b.getUnitsSold(), a.getUnitsSold()));
        dto.setTopSellingProducts(topList.stream().limit(5).collect(Collectors.toList()));

        // 5. Low stock alerts
        List<LowStockAlertDto> alerts = new ArrayList<>();
        for (Product p : allProducts) {
            for (ProductVariant v : p.getVariants()) {
                if (v.getStockQuantity() != null && v.getStockQuantity() <= 5) {
                    alerts.add(new LowStockAlertDto(p.getId(), p.getName(), v.getTitle(), v.getSku(), v.getStockQuantity()));
                }
            }
        }
        dto.setLowStockAlerts(alerts);

        return dto;
    }
}
