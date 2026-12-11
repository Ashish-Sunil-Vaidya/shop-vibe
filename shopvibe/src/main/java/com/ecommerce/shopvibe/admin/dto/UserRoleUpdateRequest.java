package com.ecommerce.shopvibe.admin.dto;

import com.ecommerce.shopvibe.user.model.Role;
import jakarta.validation.constraints.NotNull;

public class UserRoleUpdateRequest {

    @NotNull(message = "Role is required")
    private Role role;

    public UserRoleUpdateRequest() {
    }

    public UserRoleUpdateRequest(Role role) {
        this.role = role;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }
}
