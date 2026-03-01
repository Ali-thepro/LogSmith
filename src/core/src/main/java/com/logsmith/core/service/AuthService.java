package com.logsmith.core.service;

import com.logsmith.core.dto.request.RegistrationRequest;
import com.logsmith.core.dto.response.RegistrationResponse;
import com.logsmith.core.entity.Tenant;
import com.logsmith.core.entity.User;
import com.logsmith.core.exception.ApiException;
import com.logsmith.core.exception.ErrorCode;
import com.logsmith.core.repository.TenantRepository;
import com.logsmith.core.repository.UserRepository;
import com.logsmith.core.service.keycloak.KeycloakOrganizationService;
import com.logsmith.core.service.keycloak.KeycloakUserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final KeycloakUserService keycloakUserService;
    private final KeycloakOrganizationService keycloakOrganizationService;
    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;
    private final RoleService roleService;

    private static final Pattern NONLATIN = Pattern.compile("[^\\w-]");
    private static final Pattern WHITESPACE = Pattern.compile("\\s");

    @Transactional
    public RegistrationResponse register(RegistrationRequest request) {
        log.info("Registration for email: {}, tenant: {}", request.getEmail(), request.getTenantName());

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ApiException(ErrorCode.USER_EXISTS, "User already exists: " + request.getEmail());
        }

        String tenantAlias = generateAlias(request.getTenantName());

        if (tenantRepository.existsByAlias(tenantAlias)) {
            throw new ApiException(ErrorCode.TENANT_EXISTS, "Tenant already exists: " + tenantAlias);
        }

        List<String> domains = request.getDomains();
        String keycloakUserId = null;
        String keycloakOrgId = null;

        try {
            keycloakUserId = keycloakUserService.createUser(
                    request.getEmail(),
                    request.getPassword(),
                    request.getFirstName(),
                    request.getLastName()
            );

            keycloakOrgId = keycloakOrganizationService.createOrganization(
                    request.getTenantName(),
                    tenantAlias,
                    domains
            );

            keycloakOrganizationService.addMember(keycloakOrgId, keycloakUserId);

            Tenant tenant = Tenant.builder()
                    .keycloakOrgId(keycloakOrgId)
                    .name(request.getTenantName())
                    .alias(tenantAlias)
                    .domains(domains != null ? new ArrayList<>(domains) : new ArrayList<>())
                    .build();
            tenant = tenantRepository.save(tenant);

            User user = User.builder()
                    .keycloakId(keycloakUserId)
                    .email(request.getEmail())
                    .firstName(request.getFirstName())
                    .lastName(request.getLastName())
                    .displayName(request.getFirstName() + " " + request.getLastName())
                    .build();
            user.addTenant(tenant);
            user = userRepository.save(user);

            roleService.seedRolesForTenant(tenant);
            roleService.assignDefaultRoleToUser(user, tenant, "ADMIN");

            try {
                keycloakUserService.sendVerificationEmail(keycloakUserId);
            } catch (Exception e) {
                log.warn("Failed to send verification email: {}", e.getMessage());
            }

            log.info("Registration successful: {}", request.getEmail());

            return RegistrationResponse.builder()
                    .userId(user.getId())
                    .email(user.getEmail())
                    .tenantId(tenant.getId())
                    .tenantName(tenant.getName())
                    .tenantAlias(tenant.getAlias())
                    .message("Registration successful. Please verify your email.")
                    .build();

        } catch (ApiException e) {
            rollback(keycloakUserId, keycloakOrgId);
            throw e;
        } catch (Exception e) {
            log.error("Registration failed: {}", request.getEmail(), e);
            rollback(keycloakUserId, keycloakOrgId);
            throw new ApiException(ErrorCode.KEYCLOAK_ERROR, "Registration failed");
        }
    }

    private void rollback(String userId, String orgId) {
        if (orgId != null) {
            try { keycloakOrganizationService.deleteOrganization(orgId); } catch (Exception ignored) {}
        }
        if (userId != null) {
            try { keycloakUserService.deleteUser(userId); } catch (Exception ignored) {}
        }
    }

    private String generateAlias(String name) {
        String nowhitespace = WHITESPACE.matcher(name).replaceAll("-");
        String normalized = Normalizer.normalize(nowhitespace, Normalizer.Form.NFD);
        String slug = NONLATIN.matcher(normalized).replaceAll("");
        return slug.toLowerCase(Locale.ENGLISH).replaceAll("-+", "-").replaceAll("^-|-$", "");
    }
}
