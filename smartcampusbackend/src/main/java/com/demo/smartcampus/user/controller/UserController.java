package com.demo.smartcampus.user.controller;

import com.demo.smartcampus.user.dto.RoleAssignmentRequest;
import com.demo.smartcampus.user.dto.AccountStatusRequest;
import com.demo.smartcampus.user.dto.ChangePasswordRequest;
import com.demo.smartcampus.user.dto.CreateAdministratorRequest;
import com.demo.smartcampus.user.dto.CreateUserRequest;
import com.demo.smartcampus.user.entity.UserRole;
import com.demo.smartcampus.user.dto.UserResponse;
import com.demo.smartcampus.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public UserResponse getCurrentUser(Authentication authentication) {
        return userService.findByEmail(authentication.getName())
                .map(UserResponse::fromEntity)
                .orElseThrow(() -> new IllegalArgumentException("Authenticated user was not found"));
    }

    @GetMapping("/me/settings")
    public UserResponse getCurrentUserSettings(Authentication authentication) {
        return getCurrentUser(authentication);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMINISTRATOR', 'SUPERADMIN')")
    public List<UserResponse> findAll() {
        return userService.findAll().stream()
                .map(UserResponse::fromEntity)
                .toList();
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMINISTRATOR', 'SUPERADMIN')")
    public ResponseEntity<UserResponse> createUser(
            @Valid @RequestBody CreateUserRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                UserResponse.fromEntity(userService.createUser(request, getRole(authentication)))
        );
    }

    @PostMapping("/admins")
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<UserResponse> createAdministrator(
            @Valid @RequestBody CreateAdministratorRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(UserResponse.fromEntity(userService.createAdministrator(request)));
    }

    @PatchMapping("/{id}/role")
    @PreAuthorize("hasAnyRole('ADMINISTRATOR', 'SUPERADMIN')")
    public UserResponse assignRole(
            @PathVariable UUID id,
            @Valid @RequestBody RoleAssignmentRequest request,
            Authentication authentication
    ) {
        return UserResponse.fromEntity(userService.assignRole(id, request.getRole(), getRole(authentication)));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMINISTRATOR', 'SUPERADMIN')")
    public UserResponse setEnabled(
            @PathVariable UUID id,
            @Valid @RequestBody AccountStatusRequest request,
            Authentication authentication
    ) {
        return UserResponse.fromEntity(
                userService.setEnabled(id, request.getEnabled(), getRole(authentication))
        );
    }

    @PatchMapping("/me/password")
    public ResponseEntity<Void> changeOwnPassword(
            @Valid @RequestBody ChangePasswordRequest request,
            Authentication authentication
    ) {
        userService.changePassword(authentication.getName(), request);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/me")
    public ResponseEntity<Void> deleteOwnAccount(Authentication authentication) {
        userService.deleteOwnAccount(authentication.getName());
        return ResponseEntity.noContent().build();
    }

    private UserRole getRole(Authentication authentication) {
        return UserRole.valueOf(authentication.getAuthorities().stream()
                .filter(authority -> authority.getAuthority().startsWith("ROLE_"))
                .map(authority -> authority.getAuthority().substring("ROLE_".length()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Authenticated user has no role")));
    }
}
