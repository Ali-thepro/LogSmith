package com.logsmith.core.unit.controller;

import com.logsmith.core.config.SecurityConfig;
import com.logsmith.core.controller.AuthController;
import com.logsmith.core.dto.request.RegistrationRequest;
import com.logsmith.core.dto.response.RegistrationResponse;
import com.logsmith.core.exception.ApiException;
import com.logsmith.core.exception.ErrorCode;
import com.logsmith.core.exception.GlobalExceptionHandler;
import com.logsmith.core.security.JwtTenantExtractor;
import com.logsmith.core.security.WebhookSecurityFilter;
import com.logsmith.core.service.AuthService;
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

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
@AutoConfigureMockMvc(addFilters = false)
@DisplayName("AuthController Tests")
class AuthControllerTest extends BaseControllerTest {

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private JwtTenantExtractor jwtTenantExtractor;

    @MockitoBean
    private WebhookSecurityFilter webhookSecurityFilter;

    @Nested
    @DisplayName("POST /auth/register")
    class RegisterTests {

        @Test
        @DisplayName("should register user successfully")
        void register_Success_Returns201() throws Exception {
            // Given
            RegistrationRequest request = TestDataFactory.createRegistrationRequest();
            RegistrationResponse response = RegistrationResponse.builder()
                    .userId(UUID.randomUUID())
                    .email(request.getEmail())
                    .tenantId(UUID.randomUUID())
                    .tenantName(request.getTenantName())
                    .tenantAlias("acme-corp")
                    .message("Registration successful")
                    .build();

            when(authService.register(any(RegistrationRequest.class))).thenReturn(response);

            // When/Then
            mockMvc.perform(post("/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.email").value(request.getEmail()))
                    .andExpect(jsonPath("$.tenantName").value(request.getTenantName()))
                    .andExpect(jsonPath("$.message").value("Registration successful"));
        }

        @Test
        @DisplayName("should return 400 for missing email")
        void register_MissingEmail_Returns400() throws Exception {
            // Given
            RegistrationRequest request = TestDataFactory.createRegistrationRequest();
            request.setEmail(null);

            // When/Then
            mockMvc.perform(post("/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                    .andExpect(jsonPath("$.errors.email").exists());
        }

        @Test
        @DisplayName("should return 400 for invalid email format")
        void register_InvalidEmail_Returns400() throws Exception {
            // Given
            RegistrationRequest request = TestDataFactory.createRegistrationRequest();
            request.setEmail("not-an-email");

            // When/Then
            mockMvc.perform(post("/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                    .andExpect(jsonPath("$.errors.email").exists());
        }

        @Test
        @DisplayName("should return 400 for missing password")
        void register_MissingPassword_Returns400() throws Exception {
            // Given
            RegistrationRequest request = TestDataFactory.createRegistrationRequest();
            request.setPassword(null);

            // When/Then
            mockMvc.perform(post("/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                    .andExpect(jsonPath("$.errors.password").exists());
        }

        @Test
        @DisplayName("should return 400 for short password")
        void register_ShortPassword_Returns400() throws Exception {
            // Given
            RegistrationRequest request = TestDataFactory.createRegistrationRequest();
            request.setPassword("short");

            // When/Then
            mockMvc.perform(post("/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                    .andExpect(jsonPath("$.errors.password").exists());
        }

        @Test
        @DisplayName("should return 400 for missing tenant name")
        void register_MissingTenantName_Returns400() throws Exception {
            // Given
            RegistrationRequest request = TestDataFactory.createRegistrationRequest();
            request.setTenantName(null);

            // When/Then
            mockMvc.perform(post("/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                    .andExpect(jsonPath("$.errors.tenantName").exists());
        }

        @Test
        @DisplayName("should return 400 for short tenant name")
        void register_ShortTenantName_Returns400() throws Exception {
            // Given
            RegistrationRequest request = TestDataFactory.createRegistrationRequest();
            request.setTenantName("A");

            // When/Then
            mockMvc.perform(post("/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                    .andExpect(jsonPath("$.errors.tenantName").exists());
        }

        @Test
        @DisplayName("should return 409 when user already exists")
        void register_UserExists_Returns409() throws Exception {
            // Given
            RegistrationRequest request = TestDataFactory.createRegistrationRequest();

            when(authService.register(any(RegistrationRequest.class)))
                    .thenThrow(new ApiException(ErrorCode.USER_EXISTS, "User already exists"));

            // When/Then
            mockMvc.perform(post("/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("USER_EXISTS"));
        }

        @Test
        @DisplayName("should return 409 when tenant already exists")
        void register_TenantExists_Returns409() throws Exception {
            // Given
            RegistrationRequest request = TestDataFactory.createRegistrationRequest();

            when(authService.register(any(RegistrationRequest.class)))
                    .thenThrow(new ApiException(ErrorCode.TENANT_EXISTS, "Tenant already exists"));

            // When/Then
            mockMvc.perform(post("/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("TENANT_EXISTS"));
        }

        @Test
        @DisplayName("should return 503 when Keycloak is unavailable")
        void register_KeycloakError_Returns503() throws Exception {
            // Given
            RegistrationRequest request = TestDataFactory.createRegistrationRequest();

            when(authService.register(any(RegistrationRequest.class)))
                    .thenThrow(new ApiException(ErrorCode.KEYCLOAK_ERROR, "Keycloak unavailable"));

            // When/Then
            mockMvc.perform(post("/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isServiceUnavailable())
                    .andExpect(jsonPath("$.code").value("KEYCLOAK_ERROR"));
        }

        @Test
        @DisplayName("should return 400 for invalid JSON")
        void register_InvalidJson_Returns400() throws Exception {
            // Given
            String invalidJson = "not valid json";

            // When/Then
            mockMvc.perform(post("/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(invalidJson))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        }
    }
}
