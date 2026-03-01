package com.logsmith.core.controller;

import com.logsmith.core.dto.request.AssignRoleRequest;
import com.logsmith.core.dto.request.CreateTenantRequest;
import com.logsmith.core.dto.request.InviteUserRequest;
import com.logsmith.core.dto.request.UpdateTenantRequest;
import com.logsmith.core.dto.response.InvitationResponse;
import com.logsmith.core.dto.response.TenantResponse;
import com.logsmith.core.dto.response.UserRolesResponse;
import com.logsmith.core.entity.Tenant;
import com.logsmith.core.service.RoleService;
import com.logsmith.core.service.TenantService;
import org.springframework.security.access.prepost.PreAuthorize;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/tenants")
@RequiredArgsConstructor
public class TenantController {

    private final TenantService tenantService;
    private final RoleService roleService;

    @PostMapping
    public ResponseEntity<TenantResponse> createTenant(@Valid @RequestBody CreateTenantRequest request) {
        log.info("Creating new tenant: {}", request.getName());
        TenantResponse response = tenantService.createTenant(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/current")
    @PreAuthorize("@auth.hasPermission('tenant:read')")
    public ResponseEntity<TenantResponse> getCurrentTenant() {
        log.debug("Getting current tenant");
        TenantResponse response = tenantService.getCurrentTenant();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    @PreAuthorize("@auth.hasPermission('tenant:read')")
    public ResponseEntity<TenantResponse> getTenantById(@PathVariable UUID id) {
        log.debug("Getting tenant by id: {}", id);
        TenantResponse response = tenantService.getTenantById(id);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}")
    @PreAuthorize("@auth.hasPermission('tenant:update')")
    public ResponseEntity<TenantResponse> updateTenant(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateTenantRequest request) {
        log.debug("Updating tenant: {}", id);
        TenantResponse response = tenantService.updateTenant(id, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@auth.hasPermission('tenant:delete')")
    public ResponseEntity<Void> deleteTenant(@PathVariable UUID id) {
        log.info("Deleting tenant: {}", id);
        tenantService.deleteTenant(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/invite")
    @PreAuthorize("@auth.hasPermission('tenant:invite')")
    public ResponseEntity<String> inviteUserByEmail(
            @PathVariable UUID id,
            @Valid @RequestBody InviteUserRequest request) {
        log.info("Inviting user {} to tenant {}", request.getEmail(), id);
        tenantService.inviteUserByEmail(id, request);
        return ResponseEntity.ok("An invite has been sent to " + request.getEmail());
    }

    @GetMapping("/{id}/invitations")
    @PreAuthorize("@auth.hasPermission('tenant:invite')")
    public ResponseEntity<List<InvitationResponse>> getInvitations(@PathVariable UUID id) {
        log.debug("Getting invitations for tenant: {}", id);
        List<InvitationResponse> invitations = tenantService.getInvitations(id);
        return ResponseEntity.ok(invitations);
    }

    @DeleteMapping("/{id}/invitations/{invitationId}")
    @PreAuthorize("@auth.hasPermission('tenant:invite')")
    public ResponseEntity<Void> deleteInvitation(
            @PathVariable UUID id,
            @PathVariable String invitationId) {
        log.info("Deleting invitation {} from tenant {}", invitationId, id);
        tenantService.deleteInvitation(id, invitationId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/invitations/{invitationId}/resend")
    @PreAuthorize("@auth.hasPermission('tenant:invite')")
    public ResponseEntity<Void> resendInvitation(
            @PathVariable UUID id,
            @PathVariable String invitationId) {
        log.info("Resending invitation {} for tenant {}", invitationId, id);
        tenantService.resendInvitation(id, invitationId);
        return ResponseEntity.noContent().build();
    }


    @DeleteMapping("/{id}/members/{userId}")
    @PreAuthorize("@auth.hasPermission('tenant:remove_member')")
    public ResponseEntity<Void> removeMember(
            @PathVariable UUID id,
            @PathVariable UUID userId) {
        log.info("Removing user {} from tenant {}", userId, id);
        tenantService.removeMember(id, userId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/members/{userId}/roles")
    @PreAuthorize("@auth.hasPermission('user:read')")
    public ResponseEntity<UserRolesResponse> getMemberRoles(
            @PathVariable UUID id,
            @PathVariable UUID userId) {
        log.debug("Getting roles for user {} in tenant {}", userId, id);
        Tenant tenant = tenantService.getCurrentTenantEntity();
        UserRolesResponse response = roleService.getUserRoles(userId, tenant);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/members/{userId}/roles")
    @PreAuthorize("@auth.hasPermission('user:manage_roles')")
    public ResponseEntity<Void> assignRole(
            @PathVariable UUID id,
            @PathVariable UUID userId,
            @Valid @RequestBody AssignRoleRequest request) {
        log.info("Assigning role {} to user {} in tenant {}", request.getRoleId(), userId, id);
        Tenant tenant = tenantService.getCurrentTenantEntity();
        roleService.assignRoleToUser(userId, request.getRoleId(), tenant);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}/members/{userId}/roles/{roleId}")
    @PreAuthorize("@auth.hasPermission('user:manage_roles')")
    public ResponseEntity<Void> removeRole(
            @PathVariable UUID id,
            @PathVariable UUID userId,
            @PathVariable UUID roleId) {
        log.info("Removing role {} from user {} in tenant {}", roleId, userId, id);
        Tenant tenant = tenantService.getCurrentTenantEntity();
        roleService.removeRoleFromUser(userId, roleId, tenant);
        return ResponseEntity.noContent().build();
    }
}
