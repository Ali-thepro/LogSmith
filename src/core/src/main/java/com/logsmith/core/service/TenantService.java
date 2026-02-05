package com.logsmith.core.service;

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
import com.logsmith.core.security.TenantContextHolder;
import com.logsmith.core.service.keycloak.KeycloakOrganizationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class TenantService {

    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;
    private final KeycloakOrganizationService keycloakOrganizationService;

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
        if (request.getHotRetentionDays() != null) {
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
