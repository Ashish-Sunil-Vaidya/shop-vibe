package com.ecommerce.shopvibe.admin.controller;

import com.ecommerce.shopvibe.admin.dto.AdminUserDto;
import com.ecommerce.shopvibe.admin.dto.DashboardStatsResponse;
import com.ecommerce.shopvibe.admin.dto.UserRoleUpdateRequest;
import com.ecommerce.shopvibe.admin.service.AdminService;
import com.ecommerce.shopvibe.catalog.model.Category;
import com.ecommerce.shopvibe.order.dto.OrderDto;
import com.ecommerce.shopvibe.order.model.OrderStatus;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/dashboard/stats")
    public ResponseEntity<DashboardStatsResponse> getDashboardStats() {
        return ResponseEntity.ok(adminService.getDashboardStats());
    }

    @GetMapping("/users")
    public ResponseEntity<List<AdminUserDto>> getAllUsers() {
        return ResponseEntity.ok(adminService.getAllUsers());
    }

    @PatchMapping("/users/{id}/role")
    public ResponseEntity<AdminUserDto> updateUserRole(
            @PathVariable Long id,
            @Valid @RequestBody UserRoleUpdateRequest request
    ) {
        return ResponseEntity.ok(adminService.updateUserRole(id, request.getRole()));
    }

    @GetMapping("/orders")
    public ResponseEntity<List<OrderDto>> getAllOrders(
            @RequestParam(required = false) OrderStatus status
    ) {
        return ResponseEntity.ok(adminService.getAllOrders(status));
    }

    @PostMapping("/categories")
    public ResponseEntity<Category> createCategory(@RequestBody Map<String, String> body) {
        String name = body.get("name");
        String description = body.get("description");
        String imageUrl = body.get("imageUrl");

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Category name is required");
        }

        Category created = adminService.createCategory(name, description, imageUrl);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }
}
