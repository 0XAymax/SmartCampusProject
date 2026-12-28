package com.demo.smartcampus.user.dto;

import com.demo.smartcampus.user.entity.UserRole;
import jakarta.validation.constraints.NotNull;

public class RoleAssignmentRequest {

    @NotNull(message = "Role must not be null")
    private UserRole role;

    public RoleAssignmentRequest() {
    }

    public RoleAssignmentRequest(UserRole role) {
        this.role = role;
    }

    public UserRole getRole() {
        return role;
    }

    public void setRole(UserRole role) {
        this.role = role;
    }
}
