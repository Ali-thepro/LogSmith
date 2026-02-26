package com.logsmith.core.controller;

import com.logsmith.core.dto.request.CreateRoleRequest;
import com.logsmith.core.dto.request.SetRolePermissionsRequest;
import com.logsmith.core.dto.request.UpdateRoleRequest;
import com.logsmith.core.dto.response.PermissionResponse;
import com.logsmith.core.dto.response.RoleResponse;
import com.logsmith.core.entity.Tenant;
import com.logsmith.core.service.RoleService;
import com.logsmith.core.service.TenantService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/roles")
@RequiredArgsConstructor
public class RoleController {

    private final RoleService roleService;
    private final TenantService tenantService;

    @GetMapping("/permissions")
    @PreAuthorize("@auth.hasPermission('role:read')")
    public ResponseEntity<List<PermissionResponse>> listPermissions() {
        log.debug("Listing all permissions");
        List<PermissionResponse> permissions = roleService.getAllPermissions();
        return ResponseEntity.ok(permissions);
    }

    @GetMapping
    @PreAuthorize("@auth.hasPermission('role:read')")
    public ResponseEntity<List<RoleResponse>> listRoles() {
        log.debug("Listing roles for current tenant");
        Tenant tenant = tenantService.getCurrentTenantEntity();
        List<RoleResponse> roles = roleService.getRolesForTenant(tenant);
        return ResponseEntity.ok(roles);
    }

    @GetMapping("/{id}")
    @PreAuthorize("@auth.hasPermission('role:read')")
    public ResponseEntity<RoleResponse> getRole(@PathVariable UUID id) {
        log.debug("Getting role: {}", id);
        Tenant tenant = tenantService.getCurrentTenantEntity();
        RoleResponse role = roleService.getRoleById(id, tenant);
        return ResponseEntity.ok(role);
    }

    @PostMapping
    @PreAuthorize("@auth.hasPermission('role:create')")
    public ResponseEntity<RoleResponse> createRole(@Valid @RequestBody CreateRoleRequest request) {
        log.info("Creating role: {}", request.getName());
        Tenant tenant = tenantService.getCurrentTenantEntity();
        RoleResponse role = roleService.createRole(request, tenant);
        return ResponseEntity.status(HttpStatus.CREATED).body(role);
    }

    @PutMapping("/{id}")
    @PreAuthorize("@auth.hasPermission('role:update')")
    public ResponseEntity<RoleResponse> updateRole(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateRoleRequest request) {
        log.debug("Updating role: {}", id);
        Tenant tenant = tenantService.getCurrentTenantEntity();
        RoleResponse role = roleService.updateRole(id, request, tenant);
        return ResponseEntity.ok(role);
    }

    @PutMapping("/{id}/permissions")
    @PreAuthorize("@auth.hasPermission('role:update')")
    public ResponseEntity<RoleResponse> setRolePermissions(
            @PathVariable UUID id,
            @Valid @RequestBody SetRolePermissionsRequest request) {
        log.debug("Setting permissions for role: {}", id);
        Tenant tenant = tenantService.getCurrentTenantEntity();
        RoleResponse role = roleService.setRolePermissions(id, request.getPermissionNames(), tenant);
        return ResponseEntity.ok(role);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@auth.hasPermission('role:delete')")
    public ResponseEntity<Void> deleteRole(@PathVariable UUID id) {
        log.info("Deleting role: {}", id);
        Tenant tenant = tenantService.getCurrentTenantEntity();
        roleService.deleteRole(id, tenant);
        return ResponseEntity.noContent().build();
    }
}
