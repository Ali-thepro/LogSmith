package com.logsmith.core.unit.controller;

import com.logsmith.core.config.SecurityConfig;
import com.logsmith.core.controller.internal.WebhookController;
import com.logsmith.core.dto.webhook.KeycloakSyncWebhookEvent;
import com.logsmith.core.exception.GlobalExceptionHandler;
import com.logsmith.core.service.WebhookService;
import com.logsmith.core.unit.base.BaseControllerTest;
import com.logsmith.core.util.TestDataFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(WebhookController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
@AutoConfigureMockMvc(addFilters = false)
@DisplayName("WebhookController Tests")
class WebhookControllerTest extends BaseControllerTest {

    @MockitoBean
    private WebhookService webhookService;

    @Nested
    @DisplayName("POST /internal/webhook/user-org-sync")
    class HandleSyncEventTests {

        @Test
        @DisplayName("should handle membership added event successfully")
        void handleSyncEvent_MembershipAdded_Success() throws Exception {
            // Given
            KeycloakSyncWebhookEvent event = TestDataFactory.createMembershipAddedEvent();

            doNothing().when(webhookService).handleSyncEvent(any(KeycloakSyncWebhookEvent.class));

            // When/Then
            mockMvc.perform(post("/internal/webhook/user-org-sync")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(event)))
                    .andExpect(status().isOk());

            verify(webhookService).handleSyncEvent(any(KeycloakSyncWebhookEvent.class));
        }

        @Test
        @DisplayName("should handle membership removed event successfully")
        void handleSyncEvent_MembershipRemoved_Success() throws Exception {
            // Given
            KeycloakSyncWebhookEvent event = TestDataFactory.createMembershipRemovedEvent(
                    "user-123", "org-456"
            );

            doNothing().when(webhookService).handleSyncEvent(any(KeycloakSyncWebhookEvent.class));

            // When/Then
            mockMvc.perform(post("/internal/webhook/user-org-sync")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(event)))
                    .andExpect(status().isOk());

            verify(webhookService).handleSyncEvent(any(KeycloakSyncWebhookEvent.class));
        }

        @Test
        @DisplayName("should handle user registered event successfully")
        void handleSyncEvent_UserRegistered_Success() throws Exception {
            // Given
            KeycloakSyncWebhookEvent event = TestDataFactory.createUserRegisteredEvent(
                    "user-123", "user@example.com"
            );

            doNothing().when(webhookService).handleSyncEvent(any(KeycloakSyncWebhookEvent.class));

            // When/Then
            mockMvc.perform(post("/internal/webhook/user-org-sync")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(event)))
                    .andExpect(status().isOk());

            verify(webhookService).handleSyncEvent(any(KeycloakSyncWebhookEvent.class));
        }

        @Test
        @DisplayName("should handle user updated event successfully")
        void handleSyncEvent_UserUpdated_Success() throws Exception {
            // Given
            KeycloakSyncWebhookEvent event = TestDataFactory.createUserUpdatedEvent(
                    "user-123", "user@example.com"
            );

            doNothing().when(webhookService).handleSyncEvent(any(KeycloakSyncWebhookEvent.class));

            // When/Then
            mockMvc.perform(post("/internal/webhook/user-org-sync")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(event)))
                    .andExpect(status().isOk());

            verify(webhookService).handleSyncEvent(any(KeycloakSyncWebhookEvent.class));
        }

        @Test
        @DisplayName("should return 400 for missing event type")
        void handleSyncEvent_MissingEventType_Returns400() throws Exception {
            // Given
            String invalidEvent = """
                    {
                        "operation": "CREATE",
                        "keycloakUserId": "user-123",
                        "timestamp": 1234567890
                    }
                    """;

            // When/Then
            mockMvc.perform(post("/internal/webhook/user-org-sync")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(invalidEvent))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

            verify(webhookService, never()).handleSyncEvent(any());
        }

        @Test
        @DisplayName("should return 400 for missing operation")
        void handleSyncEvent_MissingOperation_Returns400() throws Exception {
            // Given
            String invalidEvent = """
                    {
                        "eventType": "MEMBERSHIP_CHANGE",
                        "keycloakUserId": "user-123",
                        "timestamp": 1234567890
                    }
                    """;

            // When/Then
            mockMvc.perform(post("/internal/webhook/user-org-sync")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(invalidEvent))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

            verify(webhookService, never()).handleSyncEvent(any());
        }

        @Test
        @DisplayName("should return 400 for missing timestamp")
        void handleSyncEvent_MissingTimestamp_Returns400() throws Exception {
            // Given
            String invalidEvent = """
                    {
                        "eventType": "MEMBERSHIP_CHANGE",
                        "operation": "CREATE",
                        "keycloakUserId": "user-123"
                    }
                    """;

            // When/Then
            mockMvc.perform(post("/internal/webhook/user-org-sync")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(invalidEvent))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

            verify(webhookService, never()).handleSyncEvent(any());
        }

        @Test
        @DisplayName("should return 400 for invalid JSON")
        void handleSyncEvent_InvalidJson_Returns400() throws Exception {
            // Given
            String invalidJson = "not valid json";

            // When/Then
            mockMvc.perform(post("/internal/webhook/user-org-sync")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(invalidJson))
                    .andExpect(status().isBadRequest());

            verify(webhookService, never()).handleSyncEvent(any());
        }
    }
}
