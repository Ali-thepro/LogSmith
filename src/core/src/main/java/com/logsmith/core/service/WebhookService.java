package com.logsmith.core.service;

import com.logsmith.core.dto.webhook.KeycloakSyncWebhookEvent;
import com.logsmith.core.entity.Tenant;
import com.logsmith.core.entity.User;
import com.logsmith.core.repository.TenantRepository;
import com.logsmith.core.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class WebhookService {

    private final UserRepository userRepository;
    private final TenantRepository tenantRepository;
    private final RoleService roleService;

    @Transactional
    public void handleSyncEvent(KeycloakSyncWebhookEvent event) {
        log.info("Processing sync event: type={}, operation={}, userId={}, orgId={}",
                event.eventType(), event.operation(),
                event.keycloakUserId(), event.keycloakOrgId());

        switch (event.eventType()) {
            case "MEMBERSHIP_CHANGE" -> handleMembershipChange(event);
            case "USER_REGISTERED" -> handleUserCreated(event);
            case "USER_UPDATED" -> handleUserUpdated(event);
            default -> log.warn("Unknown event type: {}", event.eventType());
        }
    }

    private void handleMembershipChange(KeycloakSyncWebhookEvent event) {
        if (event.operation().equals("CREATE")) {
            handleMemberAdded(event);
        } else {
            log.warn("Unknown membership operation: {}", event.operation());
        }
    }

    private void handleMemberAdded(KeycloakSyncWebhookEvent event) {
        if (event.keycloakOrgId() == null) {
            log.warn("Member added event missing org ID");
            return;
        }

        Tenant tenant = tenantRepository.findByKeycloakOrgId(event.keycloakOrgId())
                .orElseGet(() -> createTenant(event));

        User user = userRepository.findByKeycloakId(event.keycloakUserId())
                .orElseGet(() -> createUser(event));

        if (!user.getTenants().contains(tenant)) {
            user.addTenant(tenant);
            userRepository.save(user);
            roleService.assignDefaultRoleToUser(user, tenant, "VIEWER");
            log.info("Added user {} to tenant {} with VIEWER role", user.getEmail(), tenant.getAlias());
        } else {
            log.debug("User {} already a member of tenant {}", user.getEmail(), tenant.getAlias());
        }
    }


    private void handleUserCreated(KeycloakSyncWebhookEvent event) {
        User user = userRepository.findByKeycloakId(event.keycloakUserId())
                .orElseGet(() -> createUser(event));


        // If org is provided, add user to tenant
        if (event.keycloakOrgId() != null) {
            Tenant tenant = tenantRepository.findByKeycloakOrgId(event.keycloakOrgId())
                    .orElseGet(() -> createTenant(event));

            if (!user.getTenants().contains(tenant)) {
                user.addTenant(tenant);
                userRepository.save(user);
                log.info("User {} added to tenant {}", user.getEmail(), tenant.getAlias());
            }
        } else {
            userRepository.save(user);
            log.info("Created/updated user {} (no org)", user.getEmail());
        }
    }

    private void handleUserUpdated(KeycloakSyncWebhookEvent event) {
        userRepository.findByKeycloakId(event.keycloakUserId()).ifPresentOrElse(
                user -> {
                    updateUserDetails(user, event);
                    userRepository.save(user);
                    log.info("Updated user: {}", user.getEmail());
                },
                () -> {
                    User user = createUser(event);
                    log.info("Created user from update event: {}", user.getEmail());
                }
        );
    }

    private void updateUserDetails(User user, KeycloakSyncWebhookEvent event) {
        if (event.email() != null) {
            user.setEmail(event.email());
        }
        if (event.firstName() != null) {
            user.setFirstName(event.firstName());
        }
        if (event.lastName() != null) {
            user.setLastName(event.lastName());
        }
        user.setDisplayName(user.getFirstName() + " " + user.getLastName());
    }

    private Tenant createTenant(KeycloakSyncWebhookEvent event) {
        Tenant tenant = Tenant.builder()
                .keycloakOrgId(event.keycloakOrgId())
                .alias(event.orgAlias() != null ? event.orgAlias() : event.keycloakOrgId())
                .name(event.orgName() != null ? event.orgName() : event.keycloakOrgId())
                .build();
        tenant = tenantRepository.save(tenant);
        log.info("Created tenant from webhook: alias={}, keycloakOrgId={}",
                tenant.getAlias(), tenant.getKeycloakOrgId());
        return tenant;
    }

    private User createUser(KeycloakSyncWebhookEvent event) {
        User user = User.builder()
                .keycloakId(event.keycloakUserId())
                .email(event.email() != null ? event.email() : "unknown@unknown.com")
                .firstName(event.firstName())
                .lastName(event.lastName())
                .displayName(event.firstName() + " " + event.lastName())
                .build();
        user = userRepository.save(user);
        log.info("Created user from webhook: email={}, keycloakId={}",
                user.getEmail(), user.getKeycloakId());
        return user;
    }
}
