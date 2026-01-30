package com.logsmith.core.controller;

import com.logsmith.core.dto.request.UpdateUserRequest;
import com.logsmith.core.dto.response.TenantResponse;
import com.logsmith.core.dto.response.UserResponse;
import com.logsmith.core.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    public ResponseEntity<UserResponse> getCurrentUser() {
        log.debug("Getting current user");
        UserResponse response = userService.getCurrentUser();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/me/tenants")
    public ResponseEntity<List<TenantResponse>> getCurrentUserTenants() {
        log.debug("Getting current user's tenants");
        List<TenantResponse> orgs = userService.getCurrentUserTenants();
        return ResponseEntity.ok(orgs);
    }

    @GetMapping
    public ResponseEntity<List<UserResponse>> getUsersInTenant() {
        log.debug("Getting users in current tenant");
        List<UserResponse> users = userService.getUsersInCurrentTenant();
        return ResponseEntity.ok(users);
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserResponse> getUserById(@PathVariable UUID id) {
        log.debug("Getting user by id: {}", id);
        UserResponse response = userService.getUserById(id);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}/tenants")
    public ResponseEntity<List<TenantResponse>> getUserTenants(@PathVariable UUID id) {
        log.debug("Getting tenants for user: {}", id);
        List<TenantResponse> orgs = userService.getUserTenants(id);
        return ResponseEntity.ok(orgs);
    }

    @PutMapping("/{id}")
    public ResponseEntity<UserResponse> updateUser(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateUserRequest request) {
        log.debug("Updating user: {}", id);
        UserResponse response = userService.updateUser(id, request);
        return ResponseEntity.ok(response);
    }
}
