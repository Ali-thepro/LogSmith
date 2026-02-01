package com.logsmith.core.controller.internal;

import com.logsmith.core.dto.webhook.KeycloakSyncWebhookEvent;
import com.logsmith.core.service.WebhookService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/internal/webhook")
@RequiredArgsConstructor
public class WebhookController {

    private final WebhookService webhookService;

    @PostMapping("/user-org-sync")
    public ResponseEntity<Void> handleSyncEvent(@Valid @RequestBody KeycloakSyncWebhookEvent event) {
        log.info("Received sync webhook: type={}, operation={}, userId={}, orgId={}",
                event.eventType(), event.operation(),
                event.keycloakUserId(), event.keycloakOrgId());

        webhookService.handleSyncEvent(event);

        return ResponseEntity.ok().build();
    }
}
