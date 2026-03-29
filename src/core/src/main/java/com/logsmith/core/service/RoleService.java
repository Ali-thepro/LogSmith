package com.logsmith.core.service;

import com.logsmith.core.dto.request.CreateRoleRequest;
import com.logsmith.core.dto.request.UpdateRoleRequest;
import com.logsmith.core.dto.response.PermissionResponse;
import com.logsmith.core.dto.response.RoleResponse;
import com.logsmith.core.dto.response.UserRolesResponse;
import com.logsmith.core.entity.Permission;
import com.logsmith.core.entity.Tenant;
import com.logsmith.core.entity.TenantRole;
import com.logsmith.core.entity.User;
import com.logsmith.core.entity.UserTenantRole;
import com.logsmith.core.exception.ApiException;
import com.logsmith.core.exception.ErrorCode;
import com.logsmith.core.repository.PermissionRepository;
import com.logsmith.core.repository.TenantRoleRepository;
import com.logsmith.core.repository.UserRepository;
import com.logsmith.core.repository.UserTenantRoleRepository;
import com.logsmith.core.security.SystemRoleTemplate;
import com.logsmith.shared.security.TenantContextHolder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class RoleService {

    private static final String ADMIN_ROLE_NAME = "ADMIN";

    private final TenantRoleRepository tenantRoleRepository;
    private final PermissionRepository permissionRepository;
    private final UserTenantRoleRepository userTenantRoleRepository;
    private final UserRepository userRepository;

    @Transactional
    public void seedRolesForTenant(Tenant tenant) {
        log.info("Seeding system roles for tenant: {}", tenant.getAlias());

        for (SystemRoleTemplate template : SystemRoleTemplate.all()) {
            if (tenantRoleRepository.existsByTenantAndName(tenant, template.getRoleName())) {
                log.debug("Role {} already exists for tenant {}", template.getRoleName(), tenant.getAlias());
                continue;
            }

            Set<Permission> permissions = new HashSet<>(
                    permissionRepository.findAllByNameIn(template.getPermissionNames())
            );

            TenantRole role = TenantRole.builder()
                    .tenant(tenant)
                    .name(template.getRoleName())
                    .description(template.getDescription())
                    .isSystem(template.isSystem())
                    .isImmutable(template.isImmutable())
                    .permissions(permissions)
                    .build();

            tenantRoleRepository.save(role);
            log.debug("Created system role {} for tenant {}", template.getRoleName(), tenant.getAlias());
        }

        log.info("System role seeding complete for tenant: {}", tenant.getAlias());
    }

    @Transactional(readOnly = true)
    public List<PermissionResponse> getAllPermissions() {
        return permissionRepository.findAll().stream()
                .map(PermissionResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RoleResponse> getRolesForTenant(Tenant tenant) {
        return tenantRoleRepository.findByTenant(tenant).stream()
                .map(RoleResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public RoleResponse getRoleById(UUID roleId, Tenant tenant) {
        TenantRole role = tenantRoleRepository.findById(roleId)
                .orElseThrow(() -> new ApiException(ErrorCode.ROLE_NOT_FOUND));

        validateRoleBelongsToTenant(role, tenant);

        return RoleResponse.fromEntity(role);
    }

    @Transactional
    public RoleResponse createRole(CreateRoleRequest request, Tenant tenant) {
        if (tenantRoleRepository.existsByTenantAndName(tenant, request.getName())) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "Role with name '" + request.getName() + "' already exists");
        }

        Set<Permission> permissions = resolvePermissions(request.getPermissionNames());

        TenantRole role = TenantRole.builder()
                .tenant(tenant)
                .name(request.getName())
                .description(request.getDescription())
                .isSystem(false)
                .isImmutable(false)
                .permissions(permissions)
                .build();

        role = tenantRoleRepository.save(role);
        log.info("Created custom role '{}' for tenant {}", request.getName(), tenant.getAlias());

        return RoleResponse.fromEntity(role);
    }

    @Transactional
    public RoleResponse updateRole(UUID roleId, UpdateRoleRequest request, Tenant tenant) {
        TenantRole role = tenantRoleRepository.findById(roleId)
                .orElseThrow(() -> new ApiException(ErrorCode.ROLE_NOT_FOUND));

        validateRoleBelongsToTenant(role, tenant);

        if (Boolean.TRUE.equals(role.getIsImmutable())) {
            throw new ApiException(ErrorCode.ROLE_IMMUTABLE, "Cannot modify the ADMIN role");
        }

        if (request.getName() != null) {
            if (!role.getName().equals(request.getName())
                    && tenantRoleRepository.existsByTenantAndName(tenant, request.getName())) {
                throw new ApiException(ErrorCode.VALIDATION_ERROR,
                        "Role with name '" + request.getName() + "' already exists");
            }
            role.setName(request.getName());
        }

        if (request.getDescription() != null) {
            role.setDescription(request.getDescription());
        }

        role = tenantRoleRepository.save(role);
        log.info("Updated role '{}' in tenant {}", role.getName(), tenant.getAlias());

        return RoleResponse.fromEntity(role);
    }

    @Transactional
    public RoleResponse setRolePermissions(UUID roleId, List<String> permissionNames, Tenant tenant) {
        TenantRole role = tenantRoleRepository.findById(roleId)
                .orElseThrow(() -> new ApiException(ErrorCode.ROLE_NOT_FOUND));

        validateRoleBelongsToTenant(role, tenant);

        if (Boolean.TRUE.equals(role.getIsImmutable())) {
            throw new ApiException(ErrorCode.ROLE_IMMUTABLE, "Cannot modify permissions of the ADMIN role");
        }

        Set<Permission> permissions = resolvePermissions(permissionNames);
        role.setPermissions(permissions);
        role = tenantRoleRepository.save(role);

        log.info("Updated permissions for role '{}' in tenant {}", role.getName(), tenant.getAlias());

        return RoleResponse.fromEntity(role);
    }

    @Transactional
    public void deleteRole(UUID roleId, Tenant tenant) {
        TenantRole role = tenantRoleRepository.findById(roleId)
                .orElseThrow(() -> new ApiException(ErrorCode.ROLE_NOT_FOUND));

        validateRoleBelongsToTenant(role, tenant);

        if (Boolean.TRUE.equals(role.getIsSystem())) {
            throw new ApiException(ErrorCode.ROLE_IS_SYSTEM, "Cannot delete system role: " + role.getName());
        }

        userTenantRoleRepository.deleteByTenantRole(role);
        tenantRoleRepository.delete(role);

        log.info("Deleted role '{}' from tenant {}", role.getName(), tenant.getAlias());
    }

    @Transactional
    public void assignRoleToUser(UUID userId, UUID roleId, Tenant tenant) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));

        TenantRole role = tenantRoleRepository.findById(roleId)
                .orElseThrow(() -> new ApiException(ErrorCode.ROLE_NOT_FOUND));

        validateRoleBelongsToTenant(role, tenant);

        // Only ADMIN can assign ADMIN role
        if (ADMIN_ROLE_NAME.equals(role.getName())) {
            List<String> callerRoles = TenantContextHolder.getContext().roles();
            if (callerRoles == null || !callerRoles.contains(ADMIN_ROLE_NAME)) {
                throw new ApiException(ErrorCode.FORBIDDEN, "Only ADMIN users can assign the ADMIN role");
            }
        }

        if (userTenantRoleRepository.existsByUserAndTenantAndTenantRole(user, tenant, role)) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "User already has this role");
        }

        UserTenantRole assignment = UserTenantRole.builder()
                .user(user)
                .tenant(tenant)
                .tenantRole(role)
                .build();

        userTenantRoleRepository.save(assignment);

        log.info("Assigned role '{}' to user {} in tenant {}", role.getName(), userId, tenant.getAlias());
    }

    @Transactional
    public void removeRoleFromUser(UUID userId, UUID roleId, Tenant tenant) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));

        TenantRole role = tenantRoleRepository.findById(roleId)
                .orElseThrow(() -> new ApiException(ErrorCode.ROLE_NOT_FOUND));

        validateRoleBelongsToTenant(role, tenant);

        long currentRoleCount = userTenantRoleRepository.countByUserAndTenant(user, tenant);
        if (currentRoleCount <= 1) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "User must have at least one role in the tenant");
        }

        userTenantRoleRepository.deleteByUserAndTenantAndTenantRole(user, tenant, role);

        log.info("Removed role '{}' from user {} in tenant {}", role.getName(), userId, tenant.getAlias());
    }

    @Transactional(readOnly = true)
    public UserRolesResponse getUserRoles(UUID userId, Tenant tenant) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));

        List<UserTenantRole> assignments = userTenantRoleRepository.findByUserAndTenant(user, tenant);
        List<RoleResponse> roles = assignments.stream()
                .map(utr -> RoleResponse.fromEntity(utr.getTenantRole()))
                .toList();

        Set<String> effectivePermissions = assignments.stream()
                .flatMap(utr -> utr.getTenantRole().getPermissions().stream())
                .map(Permission::getName)
                .collect(Collectors.toSet());

        return UserRolesResponse.builder()
                .userId(userId)
                .roles(roles)
                .effectivePermissions(List.copyOf(effectivePermissions))
                .build();
    }

    @Transactional(readOnly = true)
    public Map<String, Map<String, Object>> getUserPermissionsForAllTenants(String keycloakUserId) {
        List<UserTenantRole> allAssignments =
                userTenantRoleRepository.findByUserKeycloakIdWithPermissions(keycloakUserId);

        Map<String, Map<String, Object>> result = new HashMap<>();

        // Group by tenant keycloakOrgId
        Map<String, List<UserTenantRole>> byTenant = allAssignments.stream()
                .collect(Collectors.groupingBy(utr -> utr.getTenant().getKeycloakOrgId()));

        for (Map.Entry<String, List<UserTenantRole>> entry : byTenant.entrySet()) {
            String orgId = entry.getKey();
            List<UserTenantRole> assignments = entry.getValue();

            List<String> roleNames = assignments.stream()
                    .map(utr -> utr.getTenantRole().getName())
                    .distinct()
                    .toList();

            Set<String> permissions = assignments.stream()
                    .flatMap(utr -> utr.getTenantRole().getPermissions().stream())
                    .map(Permission::getName)
                    .collect(Collectors.toSet());

            Map<String, Object> orgPermissions = new HashMap<>();
            orgPermissions.put("roles", roleNames);
            orgPermissions.put("permissions", List.copyOf(permissions));

            result.put(orgId, orgPermissions);
        }

        return result;
    }

    @Transactional
    public void assignDefaultRoleToUser(User user, Tenant tenant, String roleName) {
        TenantRole role = tenantRoleRepository.findByTenantAndName(tenant, roleName)
                .orElse(null);

        if (role == null) {
            log.warn("Role {} not found for tenant {}, skipping assignment", roleName, tenant.getAlias());
            return;
        }

        if (userTenantRoleRepository.existsByUserAndTenantAndTenantRole(user, tenant, role)) {
            log.debug("User {} already has role {} in tenant {}", user.getEmail(), roleName, tenant.getAlias());
            return;
        }

        UserTenantRole assignment = UserTenantRole.builder()
                .user(user)
                .tenant(tenant)
                .tenantRole(role)
                .build();

        userTenantRoleRepository.save(assignment);
        log.info("Assigned default role '{}' to user {} in tenant {}", roleName, user.getEmail(), tenant.getAlias());
    }

    private Set<Permission> resolvePermissions(List<String> permissionNames) {
        if (permissionNames == null || permissionNames.isEmpty()) {
            return new HashSet<>();
        }

        Set<String> requestedNames = permissionNames.stream()
                .filter(name -> name != null && !name.isBlank())
                .collect(Collectors.toCollection(java.util.LinkedHashSet::new));

        if (requestedNames.isEmpty()) {
            return new HashSet<>();
        }


        List<Permission> found = permissionRepository.findAllByNameIn(permissionNames);
        if (found.size() != permissionNames.size()) {
            Set<String> foundNames = found.stream().map(Permission::getName).collect(Collectors.toSet());
            List<String> missing = permissionNames.stream()
                    .filter(name -> !foundNames.contains(name))
                    .toList();
            throw new ApiException(ErrorCode.PERMISSION_NOT_FOUND, "Unknown permissions: " + missing);
        }

        return new HashSet<>(found);
    }

    private void validateRoleBelongsToTenant(TenantRole role, Tenant tenant) {
        if (!role.getTenant().getId().equals(tenant.getId())) {
            throw new ApiException(ErrorCode.ROLE_NOT_FOUND);
        }
    }
}
