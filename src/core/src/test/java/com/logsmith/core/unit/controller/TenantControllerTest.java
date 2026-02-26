package com.logsmith.core.unit.controller;

import com.logsmith.core.config.SecurityConfig;
import com.logsmith.core.controller.TenantController;
import com.logsmith.core.dto.request.AssignRoleRequest;
import com.logsmith.core.dto.request.InviteUserRequest;
import com.logsmith.core.dto.request.CreateTenantRequest;
import com.logsmith.core.dto.request.UpdateTenantRequest;
import com.logsmith.core.dto.response.InvitationResponse;
import com.logsmith.core.dto.response.RoleResponse;
import com.logsmith.core.dto.response.TenantResponse;
import com.logsmith.core.dto.response.UserRolesResponse;
import com.logsmith.core.entity.Tenant;
import com.logsmith.core.exception.ApiException;
import com.logsmith.core.exception.ErrorCode;
import com.logsmith.core.exception.GlobalExceptionHandler;
import com.logsmith.core.service.TenantService;
import com.logsmith.core.service.RoleService;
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

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TenantController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
@AutoConfigureMockMvc(addFilters = false)
@DisplayName("TenantController Tests")
class TenantControllerTest extends BaseControllerTest {

    @MockitoBean
    private TenantService tenantService;

    @MockitoBean
    private RoleService roleService;

    @Nested
    @DisplayName("GET /tenants/current")
    class GetCurrentTenantTests {

        @Test
        @DisplayName("should return current tenant")
        void getCurrentTenant_Success() throws Exception {
            // Given
            TenantResponse response = TenantResponse.builder()
                    .id(UUID.randomUUID())
                    .name("Test Tenant")
                    .alias("test-tenant")
                    .domains(List.of("example.com"))
                    .hotRetentionDays(7)
                    .coldRetentionDays(90)
                    .isActive(true)
                    .createdAt(Instant.now())
                    .updatedAt(Instant.now())
                    .build();

            when(tenantService.getCurrentTenant()).thenReturn(response);

            // When/Then
            mockMvc.perform(get("/tenants/current"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.name").value("Test Tenant"))
                    .andExpect(jsonPath("$.alias").value("test-tenant"))
                    .andExpect(jsonPath("$.hotRetentionDays").value(7));
        }

        @Test
        @DisplayName("should return 404 when no tenant in context")
        void getCurrentTenant_NotFound_Returns404() throws Exception {
            // Given
            when(tenantService.getCurrentTenant())
                    .thenThrow(new ApiException(ErrorCode.TENANT_NOT_FOUND));

            // When/Then
            mockMvc.perform(get("/tenants/current"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("TENANT_NOT_FOUND"));
        }
    }

    @Nested
    @DisplayName("GET /tenants/{id}")
    class GetTenantByIdTests {

        @Test
        @DisplayName("should return tenant by id")
        void getTenantById_Success() throws Exception {
            // Given
            UUID tenantId = UUID.randomUUID();
            TenantResponse response = TenantResponse.builder()
                    .id(tenantId)
                    .name("Test Tenant")
                    .alias("test-tenant")
                    .build();

            when(tenantService.getTenantById(tenantId)).thenReturn(response);

            // When/Then
            mockMvc.perform(get("/tenants/{id}", tenantId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(tenantId.toString()));
        }

        @Test
        @DisplayName("should return 404 when tenant not found")
        void getTenantById_NotFound_Returns404() throws Exception {
            // Given
            UUID tenantId = UUID.randomUUID();
            when(tenantService.getTenantById(tenantId))
                    .thenThrow(new ApiException(ErrorCode.TENANT_NOT_FOUND));

            // When/Then
            mockMvc.perform(get("/tenants/{id}", tenantId))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("TENANT_NOT_FOUND"));
        }

        @Test
        @DisplayName("should return 403 for different tenant")
        void getTenantById_Forbidden_Returns403() throws Exception {
            // Given
            UUID tenantId = UUID.randomUUID();
            when(tenantService.getTenantById(tenantId))
                    .thenThrow(new ApiException(ErrorCode.FORBIDDEN));

            // When/Then
            mockMvc.perform(get("/tenants/{id}", tenantId))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        }
    }

    @Nested
    @DisplayName("PUT /tenants/{id}")
    class UpdateTenantTests {

        @Test
        @DisplayName("should update tenant successfully")
        void updateTenant_Success() throws Exception {
            // Given
            UUID tenantId = UUID.randomUUID();
            UpdateTenantRequest request = TestDataFactory.createUpdateTenantRequest();
            TenantResponse response = TenantResponse.builder()
                    .id(tenantId)
                    .name(request.getName())
                    .hotRetentionDays(request.getHotRetentionDays())
                    .coldRetentionDays(request.getColdRetentionDays())
                    .build();

            when(tenantService.updateTenant(eq(tenantId), any(UpdateTenantRequest.class)))
                    .thenReturn(response);

            // When/Then
            mockMvc.perform(put("/tenants/{id}", tenantId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.name").value(request.getName()))
                    .andExpect(jsonPath("$.hotRetentionDays").value(request.getHotRetentionDays()));
        }

        @Test
        @DisplayName("should return 400 for invalid hot retention days")
        void updateTenant_InvalidHotRetention_Returns400() throws Exception {
            // Given
            UUID tenantId = UUID.randomUUID();
            UpdateTenantRequest request = UpdateTenantRequest.builder()
                    .hotRetentionDays(0) // Invalid, must be >= 1
                    .build();

            // When/Then
            mockMvc.perform(put("/tenants/{id}", tenantId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        }

        @Test
        @DisplayName("should return 400 for hot retention days too high")
        void updateTenant_HotRetentionTooHigh_Returns400() throws Exception {
            // Given
            UUID tenantId = UUID.randomUUID();
            UpdateTenantRequest request = UpdateTenantRequest.builder()
                    .hotRetentionDays(400) // Invalid, must be <= 365
                    .build();

            // When/Then
            mockMvc.perform(put("/tenants/{id}", tenantId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        }

        @Test
        @DisplayName("should return 403 for different tenant")
        void updateTenant_Forbidden_Returns403() throws Exception {
            // Given
            UUID tenantId = UUID.randomUUID();
            UpdateTenantRequest request = TestDataFactory.createUpdateTenantRequest();

            when(tenantService.updateTenant(eq(tenantId), any(UpdateTenantRequest.class)))
                    .thenThrow(new ApiException(ErrorCode.FORBIDDEN));

            // When/Then
            mockMvc.perform(put("/tenants/{id}", tenantId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        }

        @Test
        @DisplayName("should return 400 for invalid JSON")
        void updateTenant_InvalidJson_Returns400() throws Exception {
            // Given
            UUID tenantId = UUID.randomUUID();
            String invalidJson = "not valid json";

            // When/Then
            mockMvc.perform(put("/tenants/{id}", tenantId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(invalidJson))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        }
    }

    @Nested
    @DisplayName("DELETE /tenants/{id}")
    class DeleteTenantTests {

        @Test
        @DisplayName("should delete tenant successfully")
        void deleteTenant_Success() throws Exception {
            // Given
            UUID tenantId = UUID.randomUUID();
            doNothing().when(tenantService).deleteTenant(tenantId);

            // When/Then
            mockMvc.perform(delete("/tenants/{id}", tenantId))
                    .andExpect(status().isNoContent());

            verify(tenantService).deleteTenant(tenantId);
        }

        @Test
        @DisplayName("should return 404 when tenant not found")
        void deleteTenant_NotFound_Returns404() throws Exception {
            // Given
            UUID tenantId = UUID.randomUUID();
            doThrow(new ApiException(ErrorCode.TENANT_NOT_FOUND))
                    .when(tenantService).deleteTenant(tenantId);

            // When/Then
            mockMvc.perform(delete("/tenants/{id}", tenantId))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("TENANT_NOT_FOUND"));
        }

        @Test
        @DisplayName("should return 403 for different tenant")
        void deleteTenant_Forbidden_Returns403() throws Exception {
            // Given
            UUID tenantId = UUID.randomUUID();
            doThrow(new ApiException(ErrorCode.FORBIDDEN))
                    .when(tenantService).deleteTenant(tenantId);

            // When/Then
            mockMvc.perform(delete("/tenants/{id}", tenantId))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        }
    }

    @Nested
    @DisplayName("POST /tenants/{id}/invite")
    class InviteUserByEmailTests {

        @Test
        @DisplayName("should invite user successfully")
        void inviteUserByEmail_Success() throws Exception {
            // Given
            UUID tenantId = UUID.randomUUID();
            InviteUserRequest request = TestDataFactory.createInviteUserRequest();

            doNothing().when(tenantService).inviteUserByEmail(eq(tenantId), any(InviteUserRequest.class));

            // When/Then
            mockMvc.perform(post("/tenants/{id}/invite", tenantId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(content().string(org.hamcrest.Matchers.containsString(request.getEmail())));
        }

        @Test
        @DisplayName("should return 400 for missing email")
        void inviteUserByEmail_MissingEmail_Returns400() throws Exception {
            // Given
            UUID tenantId = UUID.randomUUID();
            InviteUserRequest request = InviteUserRequest.builder()
                    .email(null)
                    .build();

            // When/Then
            mockMvc.perform(post("/tenants/{id}/invite", tenantId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        }

        @Test
        @DisplayName("should return 400 for invalid email format")
        void inviteUserByEmail_InvalidEmail_Returns400() throws Exception {
            // Given
            UUID tenantId = UUID.randomUUID();
            InviteUserRequest request = InviteUserRequest.builder()
                    .email("not-an-email")
                    .build();

            // When/Then
            mockMvc.perform(post("/tenants/{id}/invite", tenantId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        }

        @Test
        @DisplayName("should return 403 for different tenant")
        void inviteUserByEmail_Forbidden_Returns403() throws Exception {
            // Given
            UUID tenantId = UUID.randomUUID();
            InviteUserRequest request = TestDataFactory.createInviteUserRequest();

            doThrow(new ApiException(ErrorCode.FORBIDDEN))
                    .when(tenantService).inviteUserByEmail(eq(tenantId), any(InviteUserRequest.class));

            // When/Then
            mockMvc.perform(post("/tenants/{id}/invite", tenantId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        }

        @Test
        @DisplayName("should return 400 for invalid JSON")
        void inviteUserByEmail_InvalidJson_Returns400() throws Exception {
            // Given
            UUID tenantId = UUID.randomUUID();
            String invalidJson = "not valid json";

            // When/Then
            mockMvc.perform(post("/tenants/{id}/invite", tenantId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(invalidJson))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        }
    }

    @Nested
    @DisplayName("DELETE /tenants/{id}/members/{userId}")
    class RemoveMemberTests {

        @Test
        @DisplayName("should remove member successfully")
        void removeMember_Success() throws Exception {
            // Given
            UUID tenantId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();

            doNothing().when(tenantService).removeMember(tenantId, userId);

            // When/Then
            mockMvc.perform(delete("/tenants/{id}/members/{userId}", tenantId, userId))
                    .andExpect(status().isNoContent());

            verify(tenantService).removeMember(tenantId, userId);
        }

        @Test
        @DisplayName("should return 404 when user not found")
        void removeMember_UserNotFound_Returns404() throws Exception {
            // Given
            UUID tenantId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();

            doThrow(new ApiException(ErrorCode.USER_NOT_FOUND))
                    .when(tenantService).removeMember(tenantId, userId);

            // When/Then
            mockMvc.perform(delete("/tenants/{id}/members/{userId}", tenantId, userId))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
        }

        @Test
        @DisplayName("should return 403 when trying to remove self")
        void removeMember_RemoveSelf_Returns403() throws Exception {
            // Given
            UUID tenantId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();

            doThrow(new ApiException(ErrorCode.FORBIDDEN, "Cannot remove yourself"))
                    .when(tenantService).removeMember(tenantId, userId);

            // When/Then
            mockMvc.perform(delete("/tenants/{id}/members/{userId}", tenantId, userId))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        }
    }

    @Nested
    @DisplayName("GET /tenants/{id}/invitations")
    class GetInvitationsTests {

        @Test
        @DisplayName("should return invitations successfully")
        void getInvitations_Success() throws Exception {
            // Given
            UUID tenantId = UUID.randomUUID();
            List<InvitationResponse> invitations = TestDataFactory.createInvitationResponseList(2);

            when(tenantService.getInvitations(tenantId)).thenReturn(invitations);

            // When/Then
            mockMvc.perform(get("/tenants/{id}/invitations", tenantId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray())
                    .andExpect(jsonPath("$[0].email").exists())
                    .andExpect(jsonPath("$[1].email").exists());
        }

        @Test
        @DisplayName("should return 403 for different tenant")
        void getInvitations_Forbidden_Returns403() throws Exception {
            // Given
            UUID tenantId = UUID.randomUUID();

            when(tenantService.getInvitations(tenantId))
                    .thenThrow(new ApiException(ErrorCode.FORBIDDEN));

            // When/Then
            mockMvc.perform(get("/tenants/{id}/invitations", tenantId))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        }

        @Test
        @DisplayName("should return 404 when tenant not found")
        void getInvitations_TenantNotFound_Returns404() throws Exception {
            // Given
            UUID tenantId = UUID.randomUUID();

            when(tenantService.getInvitations(tenantId))
                    .thenThrow(new ApiException(ErrorCode.TENANT_NOT_FOUND));

            // When/Then
            mockMvc.perform(get("/tenants/{id}/invitations", tenantId))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("TENANT_NOT_FOUND"));
        }
    }

    @Nested
    @DisplayName("DELETE /tenants/{id}/invitations/{invitationId}")
    class DeleteInvitationTests {

        @Test
        @DisplayName("should delete invitation successfully")
        void deleteInvitation_Success() throws Exception {
            // Given
            UUID tenantId = UUID.randomUUID();
            String invitationId = UUID.randomUUID().toString();

            doNothing().when(tenantService).deleteInvitation(tenantId, invitationId);

            // When/Then
            mockMvc.perform(delete("/tenants/{id}/invitations/{invitationId}", tenantId, invitationId))
                    .andExpect(status().isNoContent());

            verify(tenantService).deleteInvitation(tenantId, invitationId);
        }

        @Test
        @DisplayName("should return 404 when invitation not found")
        void deleteInvitation_NotFound_Returns404() throws Exception {
            // Given
            UUID tenantId = UUID.randomUUID();
            String invitationId = UUID.randomUUID().toString();

            doThrow(new ApiException(ErrorCode.INVITATION_NOT_FOUND))
                    .when(tenantService).deleteInvitation(tenantId, invitationId);

            // When/Then
            mockMvc.perform(delete("/tenants/{id}/invitations/{invitationId}", tenantId, invitationId))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("INVITATION_NOT_FOUND"));
        }

        @Test
        @DisplayName("should return 403 for different tenant")
        void deleteInvitation_Forbidden_Returns403() throws Exception {
            // Given
            UUID tenantId = UUID.randomUUID();
            String invitationId = UUID.randomUUID().toString();

            doThrow(new ApiException(ErrorCode.FORBIDDEN))
                    .when(tenantService).deleteInvitation(tenantId, invitationId);

            // When/Then
            mockMvc.perform(delete("/tenants/{id}/invitations/{invitationId}", tenantId, invitationId))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        }
    }

    @Nested
    @DisplayName("POST /tenants/{id}/invitations/{invitationId}/resend")
    class ResendInvitationTests {

        @Test
        @DisplayName("should resend invitation successfully")
        void resendInvitation_Success() throws Exception {
            // Given
            UUID tenantId = UUID.randomUUID();
            String invitationId = UUID.randomUUID().toString();

            doNothing().when(tenantService).resendInvitation(tenantId, invitationId);

            // When/Then
            mockMvc.perform(post("/tenants/{id}/invitations/{invitationId}/resend", tenantId, invitationId))
                    .andExpect(status().isNoContent());

            verify(tenantService).resendInvitation(tenantId, invitationId);
        }

        @Test
        @DisplayName("should return 404 when invitation not found")
        void resendInvitation_NotFound_Returns404() throws Exception {
            // Given
            UUID tenantId = UUID.randomUUID();
            String invitationId = UUID.randomUUID().toString();

            doThrow(new ApiException(ErrorCode.INVITATION_NOT_FOUND))
                    .when(tenantService).resendInvitation(tenantId, invitationId);

            // When/Then
            mockMvc.perform(post("/tenants/{id}/invitations/{invitationId}/resend", tenantId, invitationId))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("INVITATION_NOT_FOUND"));
        }
    }

    @Nested
    @DisplayName("POST /tenants")
    class CreateTenantTests {

        @Test
        @DisplayName("should create tenant with valid request and return 201 CREATED")
        void createTenant_WithValidRequest_Returns201() throws Exception {
            // Given
            CreateTenantRequest request = CreateTenantRequest.builder()
                    .name("New Organization")
                    .domains(List.of("neworg.com"))
                    .build();

            TenantResponse response = TenantResponse.builder()
                    .id(UUID.randomUUID())
                    .name("New Organization")
                    .alias("new-organization")
                    .domains(List.of("neworg.com"))
                    .hotRetentionDays(7)
                    .coldRetentionDays(90)
                    .isActive(true)
                    .createdAt(Instant.now())
                    .updatedAt(Instant.now())
                    .build();

            when(tenantService.createTenant(any(CreateTenantRequest.class))).thenReturn(response);

            // When/Then
            mockMvc.perform(post("/tenants")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.name").value("New Organization"))
                    .andExpect(jsonPath("$.alias").value("new-organization"))
                    .andExpect(jsonPath("$.domains[0]").value("neworg.com"));
        }

        @Test
        @DisplayName("should create tenant with name only (domains optional)")
        void createTenant_WithNameOnly_Returns201() throws Exception {
            // Given
            CreateTenantRequest request = CreateTenantRequest.builder()
                    .name("Simple Org")
                    .build();

            TenantResponse response = TenantResponse.builder()
                    .id(UUID.randomUUID())
                    .name("Simple Org")
                    .alias("simple-org")
                    .domains(List.of())
                    .hotRetentionDays(7)
                    .coldRetentionDays(90)
                    .isActive(true)
                    .createdAt(Instant.now())
                    .updatedAt(Instant.now())
                    .build();

            when(tenantService.createTenant(any(CreateTenantRequest.class))).thenReturn(response);

            // When/Then
            mockMvc.perform(post("/tenants")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.name").value("Simple Org"))
                    .andExpect(jsonPath("$.alias").value("simple-org"));
        }

        @Test
        @DisplayName("should return 400 for empty name")
        void createTenant_WithEmptyName_Returns400() throws Exception {
            // Given
            CreateTenantRequest request = CreateTenantRequest.builder()
                    .name("")
                    .build();

            // When/Then
            mockMvc.perform(post("/tenants")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        }

        @Test
        @DisplayName("should return 400 for null name")
        void createTenant_WithNullName_Returns400() throws Exception {
            // Given
            CreateTenantRequest request = CreateTenantRequest.builder()
                    .name(null)
                    .build();

            // When/Then
            mockMvc.perform(post("/tenants")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        }

        @Test
        @DisplayName("should return 400 for name too short (less than 2 chars)")
        void createTenant_WithNameTooShort_Returns400() throws Exception {
            // Given
            CreateTenantRequest request = CreateTenantRequest.builder()
                    .name("A")
                    .build();

            // When/Then
            mockMvc.perform(post("/tenants")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        }

        @Test
        @DisplayName("should return 400 for name too long (more than 100 chars)")
        void createTenant_WithNameTooLong_Returns400() throws Exception {
            // Given
            String longName = "A".repeat(101);
            CreateTenantRequest request = CreateTenantRequest.builder()
                    .name(longName)
                    .build();

            // When/Then
            mockMvc.perform(post("/tenants")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        }

        @Test
        @DisplayName("should return 409 for duplicate alias")
        void createTenant_WithDuplicateAlias_Returns409() throws Exception {
            // Given
            CreateTenantRequest request = CreateTenantRequest.builder()
                    .name("Existing Org")
                    .build();

            when(tenantService.createTenant(any(CreateTenantRequest.class)))
                    .thenThrow(new ApiException(ErrorCode.TENANT_EXISTS, "Tenant already exists: existing-org"));

            // When/Then
            mockMvc.perform(post("/tenants")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("TENANT_EXISTS"));
        }

        @Test
        @DisplayName("should return 400 for invalid JSON")
        void createTenant_WithInvalidJson_Returns400() throws Exception {
            // Given
            String invalidJson = "not valid json";

            // When/Then
            mockMvc.perform(post("/tenants")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(invalidJson))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        }

        @Test
        @DisplayName("should return 503 when Keycloak is unavailable")
        void createTenant_KeycloakError_Returns503() throws Exception {
            // Given
            CreateTenantRequest request = CreateTenantRequest.builder()
                    .name("New Org")
                    .build();

            when(tenantService.createTenant(any(CreateTenantRequest.class)))
                    .thenThrow(new ApiException(ErrorCode.KEYCLOAK_ERROR, "Identity service unavailable"));

            // When/Then
            mockMvc.perform(post("/tenants")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isServiceUnavailable())
                    .andExpect(jsonPath("$.code").value("KEYCLOAK_ERROR"));
        }
    }

    @Nested
    @DisplayName("Member Role Management")
    class MemberRoleTests {

        @Test
        @DisplayName("GET /tenants/{id}/members/{userId}/roles should return user roles")
        void getMemberRoles_Success() throws Exception {
            // Given
            UUID tenantId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            Tenant tenant = TestDataFactory.createTenant();

            UserRolesResponse rolesResponse = UserRolesResponse.builder()
                    .userId(userId)
                    .roles(List.of(RoleResponse.builder().name("ADMIN").build()))
                    .effectivePermissions(List.of("tenant:read", "user:read"))
                    .build();

            when(tenantService.getCurrentTenantEntity()).thenReturn(tenant);
            when(roleService.getUserRoles(userId, tenant)).thenReturn(rolesResponse);

            // When/Then
            mockMvc.perform(get("/tenants/{id}/members/{userId}/roles", tenantId, userId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.userId").value(userId.toString()))
                    .andExpect(jsonPath("$.roles[0].name").value("ADMIN"));
        }

        @Test
        @DisplayName("GET /tenants/{id}/members/{userId}/roles should return 404 when user not found")
        void getMemberRoles_NotFound_Returns404() throws Exception {
            // Given
            UUID tenantId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            Tenant tenant = TestDataFactory.createTenant();

            when(tenantService.getCurrentTenantEntity()).thenReturn(tenant);
            when(roleService.getUserRoles(userId, tenant))
                    .thenThrow(new ApiException(ErrorCode.USER_NOT_FOUND));

            // When/Then
            mockMvc.perform(get("/tenants/{id}/members/{userId}/roles", tenantId, userId))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
        }

        @Test
        @DisplayName("POST /tenants/{id}/members/{userId}/roles should assign role successfully")
        void assignRole_Success() throws Exception {
            // Given
            UUID tenantId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            UUID roleId = UUID.randomUUID();
            Tenant tenant = TestDataFactory.createTenant();

            AssignRoleRequest request = AssignRoleRequest.builder()
                    .roleId(roleId)
                    .build();

            when(tenantService.getCurrentTenantEntity()).thenReturn(tenant);
            doNothing().when(roleService).assignRoleToUser(userId, roleId, tenant);

            // When/Then
            mockMvc.perform(post("/tenants/{id}/members/{userId}/roles", tenantId, userId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isOk());

            verify(roleService).assignRoleToUser(userId, roleId, tenant);
        }

        @Test
        @DisplayName("POST /tenants/{id}/members/{userId}/roles should return 400 for null roleId")
        void assignRole_NullRoleId_Returns400() throws Exception {
            // Given
            UUID tenantId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();

            AssignRoleRequest request = AssignRoleRequest.builder()
                    .roleId(null)
                    .build();

            // When/Then
            mockMvc.perform(post("/tenants/{id}/members/{userId}/roles", tenantId, userId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        }

        @Test
        @DisplayName("DELETE /tenants/{id}/members/{userId}/roles/{roleId} should remove role successfully")
        void removeRole_Success() throws Exception {
            // Given
            UUID tenantId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            UUID roleId = UUID.randomUUID();
            Tenant tenant = TestDataFactory.createTenant();

            when(tenantService.getCurrentTenantEntity()).thenReturn(tenant);
            doNothing().when(roleService).removeRoleFromUser(userId, roleId, tenant);

            // When/Then
            mockMvc.perform(delete("/tenants/{id}/members/{userId}/roles/{roleId}", tenantId, userId, roleId))
                    .andExpect(status().isNoContent());

            verify(roleService).removeRoleFromUser(userId, roleId, tenant);
        }

        @Test
        @DisplayName("DELETE /tenants/{id}/members/{userId}/roles/{roleId} should return 400 for last role")
        void removeRole_LastRole_Returns400() throws Exception {
            // Given
            UUID tenantId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            UUID roleId = UUID.randomUUID();
            Tenant tenant = TestDataFactory.createTenant();

            when(tenantService.getCurrentTenantEntity()).thenReturn(tenant);
            doThrow(new ApiException(ErrorCode.VALIDATION_ERROR, "User must have at least one role"))
                    .when(roleService).removeRoleFromUser(userId, roleId, tenant);

            // When/Then
            mockMvc.perform(delete("/tenants/{id}/members/{userId}/roles/{roleId}", tenantId, userId, roleId))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        }
    }
}
