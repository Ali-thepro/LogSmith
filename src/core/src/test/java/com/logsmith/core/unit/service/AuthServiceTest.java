package com.logsmith.core.unit.service;

import com.logsmith.core.dto.request.RegistrationRequest;
import com.logsmith.core.dto.response.RegistrationResponse;
import com.logsmith.core.entity.Tenant;
import com.logsmith.core.entity.User;
import com.logsmith.core.exception.ApiException;
import com.logsmith.core.exception.ErrorCode;
import com.logsmith.core.repository.TenantRepository;
import com.logsmith.core.repository.UserRepository;
import com.logsmith.core.service.AuthService;
import com.logsmith.core.service.RoleService;
import com.logsmith.core.service.keycloak.KeycloakOrganizationService;
import com.logsmith.core.service.keycloak.KeycloakUserService;
import com.logsmith.core.unit.base.BaseUnitTest;
import com.logsmith.core.util.TestDataFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@DisplayName("AuthService Tests")
class AuthServiceTest extends BaseUnitTest {

    @Mock
    private KeycloakUserService keycloakUserService;

    @Mock
    private KeycloakOrganizationService keycloakOrganizationService;

    @Mock
    private TenantRepository tenantRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleService roleService;

    @InjectMocks
    private AuthService authService;

    private RegistrationRequest request;

    @BeforeEach
    void setUp() {
        request = TestDataFactory.createRegistrationRequest();
    }

    @Nested
    @DisplayName("register()")
    class RegisterTests {

        @Test
        @DisplayName("should create user and tenant successfully")
        void register_Success_CreatesUserAndTenant() {
            // Given
            String keycloakUserId = "kc-user-123";
            String keycloakOrgId = "kc-org-456";
            Tenant savedTenant = TestDataFactory.createTenant("acme-corp", "Acme Corp");
            User savedUser = TestDataFactory.createUserWithTenant(savedTenant);

            when(userRepository.existsByEmail(request.getEmail())).thenReturn(false);
            when(tenantRepository.existsByAlias(anyString())).thenReturn(false);
            when(keycloakUserService.createUser(
                    eq(request.getEmail()),
                    eq(request.getPassword()),
                    eq(request.getFirstName()),
                    eq(request.getLastName())
            )).thenReturn(keycloakUserId);
            when(keycloakOrganizationService.createOrganization(
                    eq(request.getTenantName()),
                    anyString(),
                    eq(request.getDomains())
            )).thenReturn(keycloakOrgId);
            when(tenantRepository.save(any(Tenant.class))).thenReturn(savedTenant);
            when(userRepository.save(any(User.class))).thenReturn(savedUser);

            // When
            RegistrationResponse response = authService.register(request);

            // Then
            assertThat(response).isNotNull();
            assertThat(response.getEmail()).isEqualTo(savedUser.getEmail());
            assertThat(response.getTenantName()).isEqualTo(savedTenant.getName());
            assertThat(response.getMessage()).contains("successful");

            verify(keycloakOrganizationService).addMember(keycloakOrgId, keycloakUserId);
            verify(keycloakUserService).sendVerificationEmail(keycloakUserId);
            verify(roleService).seedRolesForTenant(any(Tenant.class));
            verify(roleService).assignDefaultRoleToUser(any(User.class), any(Tenant.class), eq("ADMIN"));
        }

        @Test
        @DisplayName("should throw exception when user already exists")
        void register_UserExists_ThrowsApiException() {
            // Given
            when(userRepository.existsByEmail(request.getEmail())).thenReturn(true);

            // When/Then
            assertThatThrownBy(() -> authService.register(request))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.USER_EXISTS);
                    });

            verify(keycloakUserService, never()).createUser(any(), any(), any(), any());
        }

        @Test
        @DisplayName("should throw exception when tenant alias already exists")
        void register_TenantExists_ThrowsApiException() {
            // Given
            when(userRepository.existsByEmail(request.getEmail())).thenReturn(false);
            when(tenantRepository.existsByAlias(anyString())).thenReturn(true);

            // When/Then
            assertThatThrownBy(() -> authService.register(request))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.TENANT_EXISTS);
                    });

            verify(keycloakUserService, never()).createUser(any(), any(), any(), any());
        }

        @Test
        @DisplayName("should rollback when Keycloak user creation fails")
        void register_KeycloakUserCreationFails_RollsBack() {
            // Given
            when(userRepository.existsByEmail(request.getEmail())).thenReturn(false);
            when(tenantRepository.existsByAlias(anyString())).thenReturn(false);
            when(keycloakUserService.createUser(any(), any(), any(), any()))
                    .thenThrow(new ApiException(ErrorCode.KEYCLOAK_ERROR, "Failed to create user"));

            // When/Then
            assertThatThrownBy(() -> authService.register(request))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.KEYCLOAK_ERROR);
                    });

            verify(tenantRepository, never()).save(any(Tenant.class));
            verify(userRepository, never()).save(any(User.class));
        }

        @Test
        @DisplayName("should rollback user when Keycloak org creation fails")
        void register_KeycloakOrgCreationFails_RollsBackUser() {
            // Given
            String keycloakUserId = "kc-user-123";

            when(userRepository.existsByEmail(request.getEmail())).thenReturn(false);
            when(tenantRepository.existsByAlias(anyString())).thenReturn(false);
            when(keycloakUserService.createUser(any(), any(), any(), any())).thenReturn(keycloakUserId);
            when(keycloakOrganizationService.createOrganization(any(), any(), any()))
                    .thenThrow(new ApiException(ErrorCode.KEYCLOAK_ERROR, "Failed to create org"));

            // When/Then
            assertThatThrownBy(() -> authService.register(request))
                    .isInstanceOf(ApiException.class);

            verify(keycloakUserService).deleteUser(keycloakUserId);
            verify(tenantRepository, never()).save(any(Tenant.class));
        }

        @Test
        @DisplayName("should rollback both user and org when addMember fails")
        void register_AddMemberFails_RollsBackBoth() {
            // Given
            String keycloakUserId = "kc-user-123";
            String keycloakOrgId = "kc-org-456";

            when(userRepository.existsByEmail(request.getEmail())).thenReturn(false);
            when(tenantRepository.existsByAlias(anyString())).thenReturn(false);
            when(keycloakUserService.createUser(any(), any(), any(), any())).thenReturn(keycloakUserId);
            when(keycloakOrganizationService.createOrganization(any(), any(), any())).thenReturn(keycloakOrgId);
            doThrow(new ApiException(ErrorCode.KEYCLOAK_ERROR, "Failed to add member"))
                    .when(keycloakOrganizationService).addMember(keycloakOrgId, keycloakUserId);

            // When/Then
            assertThatThrownBy(() -> authService.register(request))
                    .isInstanceOf(ApiException.class);

            verify(keycloakOrganizationService).deleteOrganization(keycloakOrgId);
            verify(keycloakUserService).deleteUser(keycloakUserId);
        }

        @Test
        @DisplayName("should succeed even when verification email fails")
        void register_VerificationEmailFails_Succeeds() {
            // Given
            String keycloakUserId = "kc-user-123";
            String keycloakOrgId = "kc-org-456";
            Tenant savedTenant = TestDataFactory.createTenant("acme-corp", "Acme Corp");
            User savedUser = TestDataFactory.createUserWithTenant(savedTenant);

            when(userRepository.existsByEmail(request.getEmail())).thenReturn(false);
            when(tenantRepository.existsByAlias(anyString())).thenReturn(false);
            when(keycloakUserService.createUser(any(), any(), any(), any())).thenReturn(keycloakUserId);
            when(keycloakOrganizationService.createOrganization(any(), any(), any())).thenReturn(keycloakOrgId);
            when(tenantRepository.save(any(Tenant.class))).thenReturn(savedTenant);
            when(userRepository.save(any(User.class))).thenReturn(savedUser);
            doThrow(new RuntimeException("Email service unavailable"))
                    .when(keycloakUserService).sendVerificationEmail(keycloakUserId);

            // When
            RegistrationResponse response = authService.register(request);

            // Then
            assertThat(response).isNotNull();
            assertThat(response.getEmail()).isEqualTo(savedUser.getEmail());
        }

        @Test
        @DisplayName("should save tenant with correct domains")
        void register_Success_SavesTenantWithDomains() {
            // Given
            String keycloakUserId = "kc-user-123";
            String keycloakOrgId = "kc-org-456";
            Tenant savedTenant = TestDataFactory.createTenant("acme-corp", "Acme Corp");
            User savedUser = TestDataFactory.createUserWithTenant(savedTenant);
            request.setDomains(List.of("acme.com", "acme.org"));

            when(userRepository.existsByEmail(request.getEmail())).thenReturn(false);
            when(tenantRepository.existsByAlias(anyString())).thenReturn(false);
            when(keycloakUserService.createUser(any(), any(), any(), any())).thenReturn(keycloakUserId);
            when(keycloakOrganizationService.createOrganization(any(), any(), any())).thenReturn(keycloakOrgId);
            when(tenantRepository.save(any(Tenant.class))).thenReturn(savedTenant);
            when(userRepository.save(any(User.class))).thenReturn(savedUser);

            // When
            authService.register(request);

            // Then
            ArgumentCaptor<Tenant> tenantCaptor = ArgumentCaptor.forClass(Tenant.class);
            verify(tenantRepository).save(tenantCaptor.capture());
            Tenant capturedTenant = tenantCaptor.getValue();
            assertThat(capturedTenant.getDomains()).containsExactlyElementsOf(request.getDomains());
        }
    }

    @Nested
    @DisplayName("generateAlias()")
    class GenerateAliasTests {

        @Test
        @DisplayName("should normalize special characters")
        void generateAlias_NormalizesSpecialChars() {
            // Given
            request.setTenantName("Acme Corp!");

            when(userRepository.existsByEmail(anyString())).thenReturn(false);
            when(tenantRepository.existsByAlias(anyString())).thenReturn(false);
            when(keycloakUserService.createUser(any(), any(), any(), any())).thenReturn("user-id");
            when(keycloakOrganizationService.createOrganization(any(), anyString(), any()))
                    .thenAnswer(invocation -> {
                        String alias = invocation.getArgument(1);
                        assertThat(alias).isEqualTo("acme-corp");
                        return "org-id";
                    });
            when(tenantRepository.save(any())).thenReturn(TestDataFactory.createTenant());
            when(userRepository.save(any())).thenReturn(TestDataFactory.createUser());

            // When
            authService.register(request);

            // Then
            verify(keycloakOrganizationService).createOrganization(
                    eq("Acme Corp!"),
                    eq("acme-corp"),
                    any()
            );
        }

        @Test
        @DisplayName("should handle whitespace")
        void generateAlias_HandlesWhitespace() {
            // Given
            request.setTenantName("My Company Name");

            when(userRepository.existsByEmail(anyString())).thenReturn(false);
            when(tenantRepository.existsByAlias(anyString())).thenReturn(false);
            when(keycloakUserService.createUser(any(), any(), any(), any())).thenReturn("user-id");
            when(keycloakOrganizationService.createOrganization(any(), anyString(), any()))
                    .thenAnswer(invocation -> {
                        String alias = invocation.getArgument(1);
                        assertThat(alias).isEqualTo("my-company-name");
                        return "org-id";
                    });
            when(tenantRepository.save(any())).thenReturn(TestDataFactory.createTenant());
            when(userRepository.save(any())).thenReturn(TestDataFactory.createUser());

            // When
            authService.register(request);

            // Then
            verify(keycloakOrganizationService).createOrganization(
                    eq("My Company Name"),
                    eq("my-company-name"),
                    any()
            );
        }

        @Test
        @DisplayName("should handle unicode characters")
        void generateAlias_HandlesUnicode() {
            // Given
            request.setTenantName("Café Münster");

            when(userRepository.existsByEmail(anyString())).thenReturn(false);
            when(tenantRepository.existsByAlias(anyString())).thenReturn(false);
            when(keycloakUserService.createUser(any(), any(), any(), any())).thenReturn("user-id");
            when(keycloakOrganizationService.createOrganization(any(), anyString(), any()))
                    .thenAnswer(invocation -> {
                        String alias = invocation.getArgument(1);
                        assertThat(alias).isEqualTo("cafe-munster");
                        return "org-id";
                    });
            when(tenantRepository.save(any())).thenReturn(TestDataFactory.createTenant());
            when(userRepository.save(any())).thenReturn(TestDataFactory.createUser());

            // When
            authService.register(request);

            // Then
            verify(keycloakOrganizationService).createOrganization(
                    eq("Café Münster"),
                    eq("cafe-munster"),
                    any()
            );
        }
    }
}
