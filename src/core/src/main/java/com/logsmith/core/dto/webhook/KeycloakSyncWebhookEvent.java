package com.logsmith.core.dto.webhook;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record KeycloakSyncWebhookEvent(
        @NotBlank String eventType,
        @NotBlank String operation,

        String keycloakUserId,
        String email,
        String firstName,
        String lastName,

        // null for user updated
        String keycloakOrgId,
        String orgAlias,
        String orgName,

        @NotNull Long timestamp
) {
}
