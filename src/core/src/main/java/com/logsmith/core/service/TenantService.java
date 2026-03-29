package com.logsmith.core.service;

import com.logsmith.core.dto.request.CreateTenantRequest;
import com.logsmith.core.dto.request.InviteUserRequest;
import com.logsmith.core.dto.request.UpdateTenantRequest;
import com.logsmith.core.dto.response.InvitationResponse;
import com.logsmith.core.dto.response.TenantResponse;
import com.logsmith.core.entity.Tenant;
import com.logsmith.core.entity.User;
import com.logsmith.core.exception.ApiException;
import com.logsmith.core.exception.ErrorCode;
import com.logsmith.core.repository.TenantRepository;
import com.logsmith.core.repository.UserRepository;
import com.logsmith.shared.security.TenantContextHolder;
import com.logsmith.core.service.keycloak.KeycloakOrganizationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class TenantService {

    private static final Pattern NONLATIN = Pattern.compile("[^\\w-]");
    private static final Pattern WHITESPACE = Pattern.compile("\\s");

    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;
    private final KeycloakOrganizationService keycloakOrganizationService;
    private final RoleService roleService;
    private final IsmPolicyService ismPolicyService;

    @Transactional
    public TenantResponse createTenant(CreateTenantRequest request) {
        log.info("Creating new tenant: {}", request.getName());

        String tenantAlias = generateAlias(request.getName());

        if (tenantRepository.existsByAlias(tenantAlias)) {
            throw new ApiException(ErrorCode.TENANT_EXISTS, "Tenant already exists: " + tenantAlias);
        }

        String currentUserId = TenantContextHolder.getUserId();
        User currentUser = userRepository.findByKeycloakId(currentUserId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND, "Current user not found"));

        String keycloakOrgId = null;

        try {
            keycloakOrgId = keycloakOrganizationService.createOrganization(
                    request.getName(),
                    tenantAlias,
                    request.getDomains()
            );

            keycloakOrganizationService.addMember(keycloakOrgId, currentUserId);

            Tenant tenant = Tenant.builder()
                    .keycloakOrgId(keycloakOrgId)
                    .name(request.getName())
                    .alias(tenantAlias)
                    .domains(request.getDomains() != null ? new ArrayList<>(request.getDomains()) : new ArrayList<>())
                    .build();
            tenant = tenantRepository.save(tenant);

            currentUser.addTenant(tenant);
            userRepository.save(currentUser);

            roleService.seedRolesForTenant(tenant);
            roleService.assignDefaultRoleToUser(currentUser, tenant, "ADMIN");

            log.info("Created tenant: {} with alias: {}", tenant.getId(), tenantAlias);

            ismPolicyService.createPolicy(tenant);

            return TenantResponse.fromEntity(tenant);

        } catch (ApiException e) {
            rollbackKeycloakOrganization(keycloakOrgId);
            throw e;
        } catch (Exception e) {
            log.error("Failed to create tenant: {}", request.getName(), e);
            rollbackKeycloakOrganization(keycloakOrgId);
            throw new ApiException(ErrorCode.INTERNAL_ERROR, "Failed to create tenant");
        }
    }

    private void rollbackKeycloakOrganization(String orgId) {
        if (orgId != null) {
            try {
                keycloakOrganizationService.deleteOrganization(orgId);
            } catch (Exception ignored) {
                log.warn("Failed to rollback Keycloak organization: {}", orgId);
            }
        }
    }

    private String generateAlias(String name) {
        String nowhitespace = WHITESPACE.matcher(name).replaceAll("-");
        String normalized = Normalizer.normalize(nowhitespace, Normalizer.Form.NFD);
        String slug = NONLATIN.matcher(normalized).replaceAll("");
        return slug.toLowerCase(Locale.ENGLISH).replaceAll("-+", "-").replaceAll("^-|-$", "");
    }


    @Transactional(readOnly = true)
    public TenantResponse getCurrentTenant() {
        String keycloakOrgId = TenantContextHolder.getTenantId();
        if (keycloakOrgId == null) {
            throw new ApiException(ErrorCode.TENANT_NOT_FOUND, "No tenant associated with current user");
        }

        Tenant tenant = tenantRepository.findByKeycloakOrgId(keycloakOrgId)
                .orElseThrow(() -> new ApiException(ErrorCode.TENANT_NOT_FOUND));

        return TenantResponse.fromEntity(tenant);
    }

    @Transactional(readOnly = true)
    public Tenant getCurrentTenantEntity() {
        String keycloakOrgId = TenantContextHolder.getTenantId();
        if (keycloakOrgId == null) {
            throw new ApiException(ErrorCode.TENANT_NOT_FOUND);
        }

        return tenantRepository.findByKeycloakOrgId(keycloakOrgId)
                .orElseThrow(() -> new ApiException(ErrorCode.TENANT_NOT_FOUND));
    }


    @Transactional(readOnly = true)
    public TenantResponse getTenantById(UUID tenantId) {
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new ApiException(ErrorCode.TENANT_NOT_FOUND));

        // User can only access tenants they belong to
        if (!TenantContextHolder.belongsToTenant(tenant.getKeycloakOrgId())) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }

        return TenantResponse.fromEntity(tenant);
    }

    @Transactional
    public TenantResponse updateTenant(UUID tenantId, UpdateTenantRequest request) {
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new ApiException(ErrorCode.TENANT_NOT_FOUND));

        String currentTenantId = TenantContextHolder.getTenantId();
        if (!tenant.getKeycloakOrgId().equals(currentTenantId)) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }

        if (request.getName() != null) {
            tenant.setName(request.getName());
        }
        boolean retentionChanged = false;
        if (request.getHotRetentionDays() != null) {
            retentionChanged = !request.getHotRetentionDays().equals(tenant.getHotRetentionDays());
            tenant.setHotRetentionDays(request.getHotRetentionDays());
        }
        if (request.getColdRetentionDays() != null) {
            tenant.setColdRetentionDays(request.getColdRetentionDays());
        }
        if (request.getDomains() != null) {
            tenant.setDomains(new ArrayList<>(request.getDomains()));
        }

        tenant = tenantRepository.save(tenant);
        log.info("Updated tenant: {}", tenantId);

        if (retentionChanged) {
            ismPolicyService.updatePolicy(tenant);
        }

        return TenantResponse.fromEntity(tenant);
    }

    @Transactional
    public void deleteTenant(UUID tenantId) {
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new ApiException(ErrorCode.TENANT_NOT_FOUND));

        String currentTenantId = TenantContextHolder.getTenantId();
        if (!tenant.getKeycloakOrgId().equals(currentTenantId)) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }

        ismPolicyService.deletePolicy(tenant);

        keycloakOrganizationService.deleteOrganization(tenant.getKeycloakOrgId());

        // Don't delete users - they may belong to other tenants
        for (User user : userRepository.findByTenant(tenant)) {
            user.removeTenant(tenant);
            userRepository.save(user);
        }

        tenantRepository.delete(tenant);

        log.info("Deleted tenant: {}", tenantId);
    }

    @Transactional
    public void inviteUserByEmail(UUID tenantId, InviteUserRequest request) {
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new ApiException(ErrorCode.TENANT_NOT_FOUND));

        String currentTenantId = TenantContextHolder.getTenantId();
        if (!tenant.getKeycloakOrgId().equals(currentTenantId)) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }

        keycloakOrganizationService.inviteUserByEmail(
                tenant.getKeycloakOrgId(),
                request.getEmail(),
                null,
                null
        );
        log.info("Email invitation sent to {} for tenant {}", request.getEmail(), tenantId);
    }

    @Transactional(readOnly = true)
    public List<InvitationResponse> getInvitations(UUID tenantId) {
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new ApiException(ErrorCode.TENANT_NOT_FOUND));

        String currentTenantId = TenantContextHolder.getTenantId();
        if (!tenant.getKeycloakOrgId().equals(currentTenantId)) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }

        return keycloakOrganizationService.getInvitations(tenant.getKeycloakOrgId());
    }

    @Transactional
    public void deleteInvitation(UUID tenantId, String invitationId) {
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new ApiException(ErrorCode.TENANT_NOT_FOUND));

        String currentTenantId = TenantContextHolder.getTenantId();
        if (!tenant.getKeycloakOrgId().equals(currentTenantId)) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }

        keycloakOrganizationService.deleteInvitation(tenant.getKeycloakOrgId(), invitationId);
        log.info("Deleted invitation {} for tenant {}", invitationId, tenantId);
    }

    @Transactional
    public void resendInvitation(UUID tenantId, String invitationId) {
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new ApiException(ErrorCode.TENANT_NOT_FOUND));

        String currentTenantId = TenantContextHolder.getTenantId();
        if (!tenant.getKeycloakOrgId().equals(currentTenantId)) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }

        keycloakOrganizationService.resendInvitation(tenant.getKeycloakOrgId(), invitationId);
        log.info("Resent invitation {} for tenant {}", invitationId, tenantId);
    }

    @Transactional
    public void removeMember(UUID tenantId, UUID userId) {
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new ApiException(ErrorCode.TENANT_NOT_FOUND));

        String currentTenantId = TenantContextHolder.getTenantId();
        if (!tenant.getKeycloakOrgId().equals(currentTenantId)) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));

        // Can't remove yourself
        String currentUserId = TenantContextHolder.getUserId();
        if (user.getKeycloakId().equals(currentUserId)) {
            throw new ApiException(ErrorCode.FORBIDDEN, "Cannot remove yourself from the organization");
        }

        keycloakOrganizationService.removeMember(
                tenant.getKeycloakOrgId(),
                user.getKeycloakId()
        );

        user.removeTenant(tenant);
        userRepository.save(user);

        log.info("Removed user {} from tenant {}", userId, tenantId);
    }
}
