package com.logsmith.core.service;

import com.logsmith.core.dto.request.UpdateUserRequest;
import com.logsmith.core.dto.response.TenantResponse;
import com.logsmith.core.dto.response.UserResponse;
import com.logsmith.core.entity.Tenant;
import com.logsmith.core.entity.User;
import com.logsmith.core.exception.ApiException;
import com.logsmith.core.exception.ErrorCode;
import com.logsmith.core.repository.TenantRepository;
import com.logsmith.core.repository.UserRepository;
import com.logsmith.shared.security.TenantContextHolder;
import com.logsmith.core.service.keycloak.KeycloakUserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final TenantRepository tenantRepository;
    private final KeycloakUserService keycloakUserService;

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser() {
        String keycloakUserId = TenantContextHolder.getUserId();
        if (keycloakUserId == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        User user = userRepository.findByKeycloakId(keycloakUserId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));

        return UserResponse.fromEntity(user);
    }

    @Transactional(readOnly = true)
    public UserResponse getUserById(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));

        String currentTenantId = TenantContextHolder.getTenantId();
        boolean belongsToCurrentTenant = user.getTenants().stream()
                .anyMatch(t -> t.getKeycloakOrgId().equals(currentTenantId));
        if (!belongsToCurrentTenant) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }

        return UserResponse.fromEntity(user);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getUsersInCurrentTenant() {
        String keycloakOrgId = TenantContextHolder.getTenantId();
        if (keycloakOrgId == null) {
            throw new ApiException(ErrorCode.TENANT_NOT_FOUND);
        }

        Tenant tenant = tenantRepository.findByKeycloakOrgId(keycloakOrgId)
                .orElseThrow(() -> new ApiException(ErrorCode.TENANT_NOT_FOUND));

        return userRepository.findByTenant(tenant).stream()
                .map(UserResponse::fromEntity)
                .toList();
    }

    @Transactional
    public UserResponse updateUser(UUID userId, UpdateUserRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));

        String currentTenantId = TenantContextHolder.getTenantId();
        boolean belongsToCurrentTenant = user.getTenants().stream()
                .anyMatch(t -> t.getKeycloakOrgId().equals(currentTenantId));
        if (!belongsToCurrentTenant) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }

        String currentUserId = TenantContextHolder.getUserId();
        if (!user.getKeycloakId().equals(currentUserId)) {
            throw new ApiException(ErrorCode.FORBIDDEN, "Users can only update their own profile");
        }

        if (request.getFirstName() != null) {
            user.setFirstName(request.getFirstName());
        }
        if (request.getLastName() != null) {
            user.setLastName(request.getLastName());
        }

        user.setDisplayName(request.getFirstName() + " " + request.getLastName());
        user = userRepository.save(user);

        try {
            keycloakUserService.updateUser(
                    user.getKeycloakId(),
                    request.getFirstName(),
                    request.getLastName()
            );
        } catch (Exception e) {
            log.warn("Failed to sync user update to Keycloak: {}", e.getMessage());
        }

        log.info("Updated user: {}", userId);
        return UserResponse.fromEntity(user);
    }

    @Transactional(readOnly = true)
    public List<TenantResponse> getUserTenants(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));

        String currentUserId = TenantContextHolder.getUserId();
        if (!user.getKeycloakId().equals(currentUserId)) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }

        return user.getTenants().stream()
                .map(TenantResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TenantResponse> getCurrentUserTenants() {
        String keycloakUserId = TenantContextHolder.getUserId();
        if (keycloakUserId == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED);
        }

        User user = userRepository.findByKeycloakId(keycloakUserId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));

        return user.getTenants().stream()
                .map(TenantResponse::fromEntity)
                .toList();
    }
}
