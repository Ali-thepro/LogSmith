package com.logsmith.core.unit.controller;

import com.logsmith.core.config.SecurityConfig;
import com.logsmith.core.controller.AlertRuleController;
import com.logsmith.core.dto.QueryValidationResponse;
import com.logsmith.core.dto.ValidateQueryRequest;
import com.logsmith.core.dto.request.ChannelRequest;
import com.logsmith.core.dto.request.CreateAlertRuleRequest;
import com.logsmith.core.dto.request.UpdateAlertRuleRequest;
import com.logsmith.core.dto.request.UpdateAlertStatusRequest;
import com.logsmith.core.dto.response.AlertRuleFireResponse;
import com.logsmith.core.dto.response.AlertRuleResponse;
import com.logsmith.core.entity.AlertStatus;
import com.logsmith.core.entity.AlertType;
import com.logsmith.core.entity.NotificationStatus;
import com.logsmith.core.entity.NotificationChannelType;
import com.logsmith.core.exception.ApiException;
import com.logsmith.core.exception.ErrorCode;
import com.logsmith.core.service.AlertRuleService;
import com.logsmith.core.service.QueryValidationService;
import com.logsmith.core.unit.base.BaseControllerTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AlertRuleController.class)
@Import({SecurityConfig.class, com.logsmith.core.exception.GlobalExceptionHandler.class})
@AutoConfigureMockMvc(addFilters = false)
@DisplayName("AlertRuleController Tests")
class AlertRuleControllerTest extends BaseControllerTest {

    @MockitoBean
    private AlertRuleService alertRuleService;

    @MockitoBean
    private QueryValidationService queryValidationService;

    @Nested
    @DisplayName("POST /alert-rules/validate-query")
    class ValidateQueryTests {

        @Test
        @DisplayName("should return 200 with query validation result")
        void validateQuery_Success_Returns200() throws Exception {
            ValidateQueryRequest request = new ValidateQueryRequest("level:ERROR");
            QueryValidationResponse response = new QueryValidationResponse(true, null);

            when(queryValidationService.validate(eq(request.query()))).thenReturn(response);

            mockMvc.perform(post("/alert-rules/validate-query")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.valid").value(true));
        }

        @Test
        @DisplayName("should return 400 when query is missing")
        void validateQuery_MissingQuery_Returns400() throws Exception {
            ValidateQueryRequest request = new ValidateQueryRequest(null);

            mockMvc.perform(post("/alert-rules/validate-query")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                    .andExpect(jsonPath("$.errors.query").exists());
        }
    }

    @Nested
    @DisplayName("POST /alert-rules")
    class CreateAlertRuleTests {

        @Test
        @DisplayName("should create alert rule and return 201")
        void createAlertRule_Success_Returns201() throws Exception {
            CreateAlertRuleRequest request = CreateAlertRuleRequest.builder()
                    .name("My alert")
                    .description("desc")
                    .type(AlertType.SILENCE)
                    .query("level:ERROR")
                    .windowSeconds(60)
                    .cooldownSeconds(60)
                    .channels(List.of(ChannelRequest.builder()
                            .type(NotificationChannelType.EMAIL)
                            .target("alerts@example.com")
                            .build()))
                    .build();

            UUID id = UUID.randomUUID();
            AlertRuleResponse response = AlertRuleResponse.builder()
                    .id(id)
                    .name(request.getName())
                    .type(request.getType())
                    .status(AlertStatus.ENABLED)
                    .query(request.getQuery())
                    .createdAt(Instant.now())
                    .updatedAt(Instant.now())
                    .createdBy("user-123")
                    .createdByEmail("test@example.com")
                    .channels(List.of())
                    .build();

            when(alertRuleService.createAlertRule(any(CreateAlertRuleRequest.class))).thenReturn(response);

            mockMvc.perform(post("/alert-rules")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").value(id.toString()))
                    .andExpect(jsonPath("$.name").value(request.getName()))
                    .andExpect(jsonPath("$.type").value(request.getType().name()))
                    .andExpect(jsonPath("$.query").value(request.getQuery()));
        }

        @Test
        @DisplayName("should return 400 when type is invalid")
        void createAlertRule_InvalidType_Returns400() throws Exception {
            // Controller-level validation won't catch this (it's a service rule),
            // so we mock service to throw ApiException and verify the error mapping.
            CreateAlertRuleRequest request = CreateAlertRuleRequest.builder()
                    .name("My alert")
                    .type(null)
                    .query("level:ERROR")
                    .windowSeconds(60)
                    .cooldownSeconds(60)
                    .channels(List.of(ChannelRequest.builder()
                            .type(NotificationChannelType.EMAIL)
                            .target("alerts@example.com")
                            .build()))
                    .build();

            mockMvc.perform(post("/alert-rules")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        }
    }

    @Nested
    @DisplayName("DELETE /alert-rules/{id}")
    class DeleteAlertRuleTests {

        @Test
        @DisplayName("should delete alert rule and return 204")
        void deleteAlertRule_Success_Returns204() throws Exception {
            UUID id = UUID.randomUUID();
            doNothing().when(alertRuleService).deleteAlertRule(id);

            mockMvc.perform(delete("/alert-rules/{id}", id))
                    .andExpect(status().isNoContent());

            verify(alertRuleService).deleteAlertRule(id);
        }

        @Test
        @DisplayName("should return 404 when alert rule not found")
        void deleteAlertRule_NotFound_Returns404() throws Exception {
            UUID id = UUID.randomUUID();
            doThrow(new ApiException(ErrorCode.ALERT_RULE_NOT_FOUND))
                    .when(alertRuleService).deleteAlertRule(id);

            mockMvc.perform(delete("/alert-rules/{id}", id))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("ALERT_RULE_NOT_FOUND"));
        }
    }

    @Nested
    @DisplayName("GET /alert-rules")
    class GetAlertRulesTests {

        @Test
        @DisplayName("should return 200 with paged alert rules")
        void getAlertRules_Success_Returns200() throws Exception {
            UUID id = UUID.randomUUID();
            AlertRuleResponse response = AlertRuleResponse.builder()
                    .id(id)
                    .name("rule-1")
                    .type(AlertType.SILENCE)
                    .status(AlertStatus.ENABLED)
                    .query("level:ERROR")
                    .createdAt(Instant.now())
                    .updatedAt(Instant.now())
                    .channels(List.of())
                    .build();
            when(alertRuleService.getAlertRules(any())).thenReturn(new PageImpl<>(List.of(response), PageRequest.of(0, 20), 1));

            mockMvc.perform(get("/alert-rules"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[0].id").value(id.toString()))
                    .andExpect(jsonPath("$.content[0].name").value("rule-1"));
        }
    }

    @Nested
    @DisplayName("GET /alert-rules/{id}")
    class GetAlertRuleByIdTests {

        @Test
        @DisplayName("should return 200 with alert rule")
        void getAlertRule_Success_Returns200() throws Exception {
            UUID id = UUID.randomUUID();
            AlertRuleResponse response = AlertRuleResponse.builder()
                    .id(id)
                    .name("rule-1")
                    .type(AlertType.SILENCE)
                    .status(AlertStatus.ENABLED)
                    .query("level:ERROR")
                    .createdAt(Instant.now())
                    .updatedAt(Instant.now())
                    .channels(List.of())
                    .build();
            when(alertRuleService.getAlertRuleById(id)).thenReturn(response);

            mockMvc.perform(get("/alert-rules/{id}", id))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(id.toString()))
                    .andExpect(jsonPath("$.name").value("rule-1"));
        }
    }

    @Nested
    @DisplayName("PUT /alert-rules/{id}")
    class UpdateAlertRuleTests {

        @Test
        @DisplayName("should update alert rule and return 200")
        void updateAlertRule_Success_Returns200() throws Exception {
            UUID id = UUID.randomUUID();
            UpdateAlertRuleRequest request = UpdateAlertRuleRequest.builder()
                    .name("new-name")
                    .description("updated")
                    .build();
            AlertRuleResponse response = AlertRuleResponse.builder()
                    .id(id)
                    .name("new-name")
                    .description("updated")
                    .type(AlertType.SILENCE)
                    .status(AlertStatus.ENABLED)
                    .query("level:ERROR")
                    .createdAt(Instant.now())
                    .updatedAt(Instant.now())
                    .channels(List.of())
                    .build();
            when(alertRuleService.updateAlertRule(eq(id), any(UpdateAlertRuleRequest.class))).thenReturn(response);

            mockMvc.perform(put("/alert-rules/{id}", id)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(id.toString()))
                    .andExpect(jsonPath("$.name").value("new-name"));
        }
    }

    @Nested
    @DisplayName("PATCH /alert-rules/{id}/status")
    class UpdateStatusTests {

        @Test
        @DisplayName("should update status and return 200")
        void updateStatus_Success_Returns200() throws Exception {
            UUID id = UUID.randomUUID();
            UpdateAlertStatusRequest request = UpdateAlertStatusRequest.builder()
                    .status(AlertStatus.DISABLED)
                    .build();
            AlertRuleResponse response = AlertRuleResponse.builder()
                    .id(id)
                    .name("rule")
                    .status(AlertStatus.DISABLED)
                    .type(AlertType.SILENCE)
                    .query("level:ERROR")
                    .createdAt(Instant.now())
                    .updatedAt(Instant.now())
                    .channels(List.of())
                    .build();
            when(alertRuleService.updateStatus(eq(id), any(UpdateAlertStatusRequest.class))).thenReturn(response);

            mockMvc.perform(patch("/alert-rules/{id}/status", id)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("DISABLED"));
        }
    }

    @Nested
    @DisplayName("GET /alert-rules/{id}/history")
    class GetHistoryTests {

        @Test
        @DisplayName("should return 200 with paged fire history")
        void getHistory_Success_Returns200() throws Exception {
            UUID ruleId = UUID.randomUUID();
            UUID fireId = UUID.randomUUID();
            AlertRuleFireResponse fire = AlertRuleFireResponse.builder()
                    .id(fireId)
                    .alertRuleId(ruleId)
                    .evaluatedCount(10L)
                    .windowSeconds(60)
                    .notificationStatus(NotificationStatus.SUCCESS)
                    .firedAt(Instant.now())
                    .build();
            when(alertRuleService.getAlertRuleHistory(eq(ruleId), any()))
                    .thenReturn(new PageImpl<>(List.of(fire), PageRequest.of(0, 20), 1));

            mockMvc.perform(get("/alert-rules/{id}/history", ruleId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[0].id").value(fireId.toString()))
                    .andExpect(jsonPath("$.content[0].notificationStatus").value("SUCCESS"));
        }
    }
}

