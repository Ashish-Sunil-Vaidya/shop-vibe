package com.ecommerce.shopvibe.auth.dto;

import com.ecommerce.shopvibe.user.model.AuthProvider;
import com.ecommerce.shopvibe.user.model.Role;
import com.ecommerce.shopvibe.user.model.User;

import java.time.LocalDateTime;

public class UserSummaryResponse {

    private Long id;
    private String name;
    private String email;
    private Role role;
    private AuthProvider authProvider;
    private String avatarUrl;
    private LocalDateTime createdAt;

    public UserSummaryResponse() {
    }

    public UserSummaryResponse(Long id, String name, String email, Role role, LocalDateTime createdAt) {
        this(id, name, email, role, AuthProvider.LOCAL, null, createdAt);
    }

    public UserSummaryResponse(Long id, String name, String email, Role role, AuthProvider authProvider, String avatarUrl, LocalDateTime createdAt) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.role = role;
        this.authProvider = authProvider != null ? authProvider : AuthProvider.LOCAL;
        this.avatarUrl = avatarUrl;
        this.createdAt = createdAt;
    }

    public static UserSummaryResponse fromEntity(User user) {
        return new UserSummaryResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                user.getAuthProvider(),
                user.getAvatarUrl(),
                user.getCreatedAt()
        );
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public AuthProvider getAuthProvider() {
        return authProvider;
    }

    public void setAuthProvider(AuthProvider authProvider) {
        this.authProvider = authProvider;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
