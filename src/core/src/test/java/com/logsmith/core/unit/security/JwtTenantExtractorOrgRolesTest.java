package com.logsmith.core.unit.security;

import com.logsmith.shared.security.JwtTenantExtractor;
import com.logsmith.shared.security.TenantContext;
import com.logsmith.shared.security.TenantContextHolder;
import com.logsmith.core.util.JwtTestUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("JwtTenantExtractor - Organization Roles Parsing")
class JwtTenantExtractorOrgRolesTest {

    private static final String DEFAULT_USER_ID = "user-123";
    private static final String DEFAULT_EMAIL = "user@example.com";

    private final JwtTenantExtractor extractor = new JwtTenantExtractor(new JsonMapper());

    @AfterEach
    void tearDown() {
        TenantContextHolder.clear();
        RequestContextHolder.resetRequestAttributes();
    }

    private void setRequestTenantHeader(String tenantId) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        if (tenantId != null) {
            request.addHeader("X-Tenant-Id", tenantId);
        }
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    @Nested
    @DisplayName("organization_roles claim parsing")
    class OrganizationRolesClaimTests {

        @Test
        @DisplayName("should extract roles and permissions from organization_roles claim")
        void convert_WithOrgRoles_ExtractsRolesAndPermissions() {
            // Given
            String tenantId = "org-uuid-1";
            Jwt jwt = JwtTestUtils.createTestJwtWithOrgRoles(
                    DEFAULT_USER_ID, DEFAULT_EMAIL,
                    tenantId, "acme",
                    List.of("ADMIN"), List.of("log:read", "log:export", "tenant:read")
            );

            setRequestTenantHeader(null);

            // When
            extractor.convert(jwt);

            // Then
            TenantContext context = TenantContextHolder.getContext();
            assertThat(context.tenantId()).isEqualTo(tenantId);
            assertThat(context.roles()).containsExactly("ADMIN");
            assertThat(context.permissions()).containsExactlyInAnyOrder(
                    "log:read", "log:export", "tenant:read"
            );
        }

        @Test
        @DisplayName("should return empty roles and permissions when org_roles claim is missing")
        void convert_NoOrgRolesClaim_EmptyRolesAndPermissions() {
            // Given - single org, but NO organization_roles claim
            String tenantId = "org-uuid-1";
            Jwt jwt = JwtTestUtils.createTestJwt(DEFAULT_USER_ID, DEFAULT_EMAIL, Map.of(
                    "organization", Map.of("acme", Map.of("id", tenantId))
            ));

            setRequestTenantHeader(null);

            // When
            extractor.convert(jwt);

            // Then
            TenantContext context = TenantContextHolder.getContext();
            assertThat(context.tenantId()).isEqualTo(tenantId);
            assertThat(context.roles()).isEmpty();
            assertThat(context.permissions()).isEmpty();
        }

        @Test
        @DisplayName("should return empty when tenant ID not found in org_roles")
        void convert_TenantNotInOrgRoles_EmptyRolesAndPermissions() {
            // Given - org_roles has a different tenant than the one in organization
            String tenantId = "org-uuid-1";
            Jwt jwt = JwtTestUtils.createTestJwt(DEFAULT_USER_ID, DEFAULT_EMAIL, Map.of(
                    "organization", Map.of("acme", Map.of("id", tenantId)),
                    "organization_roles", Map.of("other-org-id", Map.of(
                            "roles", List.of("VIEWER"),
                            "permissions", List.of("log:read")
                    ))
            ));

            setRequestTenantHeader(null);

            // When
            extractor.convert(jwt);

            // Then
            TenantContext context = TenantContextHolder.getContext();
            assertThat(context.tenantId()).isEqualTo(tenantId);
            assertThat(context.roles()).isEmpty();
            assertThat(context.permissions()).isEmpty();
        }

        @Test
        @DisplayName("should use X-Tenant-Id header to select active tenant roles")
        void convert_WithTenantHeader_UsesSelectedTenantRoles() {
            // Given
            String tenant1Id = "org-uuid-1";
            String tenant2Id = "org-uuid-2";

            Jwt jwt = JwtTestUtils.createTestJwtWithMultipleOrgRoles(
                    DEFAULT_USER_ID, DEFAULT_EMAIL,
                    tenant1Id, "acme", List.of("ADMIN"), List.of("log:read", "log:delete"),
                    tenant2Id, "beta", List.of("VIEWER"), List.of("log:read")
            );

            setRequestTenantHeader(tenant2Id);

            // When
            extractor.convert(jwt);

            // Then
            TenantContext context = TenantContextHolder.getContext();
            assertThat(context.tenantId()).isEqualTo(tenant2Id);
            assertThat(context.roles()).containsExactly("VIEWER");
            assertThat(context.permissions()).containsExactly("log:read");
        }

        @Test
        @DisplayName("should exclude other tenant's permissions when switching tenants via header")
        void convert_WithTenantHeader_ExcludesOtherTenantPermissions() {
            // Given
            String tenant1Id = "org-uuid-1";
            String tenant2Id = "org-uuid-2";

            Jwt jwt = JwtTestUtils.createTestJwtWithMultipleOrgRoles(
                    DEFAULT_USER_ID, DEFAULT_EMAIL,
                    tenant1Id, "acme", List.of("ADMIN"), List.of("log:read", "log:delete"),
                    tenant2Id, "beta", List.of("VIEWER"), List.of("log:read")
            );

            setRequestTenantHeader(tenant2Id);

            // When
            extractor.convert(jwt);

            // Then
            TenantContext context = TenantContextHolder.getContext();
            assertThat(context.tenantId()).isEqualTo(tenant2Id);

            // Must ONLY have org-2 permissions - org-1 permissions must NOT leak
            assertThat(context.roles()).containsExactly("VIEWER");
            assertThat(context.roles()).doesNotContain("ADMIN");
            assertThat(context.permissions()).containsExactly("log:read");
            assertThat(context.permissions()).doesNotContain("log:delete");
        }

        @Test
        @DisplayName("should handle no organization claim gracefully")
        void convert_NoOrganization_EmptyContext() {
            // Given
            Jwt jwt = JwtTestUtils.createTestJwtWithoutOrganization(DEFAULT_USER_ID, DEFAULT_EMAIL);

            setRequestTenantHeader(null);

            // When
            extractor.convert(jwt);

            // Then
            TenantContext context = TenantContextHolder.getContext();
            assertThat(context.tenantId()).isNull();
            assertThat(context.roles()).isEmpty();
            assertThat(context.permissions()).isEmpty();
        }

        @Test
        @DisplayName("should handle multiple roles for one tenant")
        void convert_MultipleRoles_ExtractsAll() {
            // Given
            String tenantId = "org-uuid-1";
            Jwt jwt = JwtTestUtils.createTestJwtWithOrgRoles(
                    DEFAULT_USER_ID, DEFAULT_EMAIL,
                    tenantId, "acme",
                    List.of("EDITOR", "ANALYST"), List.of("log:read", "log:export", "service:create")
            );

            setRequestTenantHeader(null);

            // When
            extractor.convert(jwt);

            // Then
            TenantContext context = TenantContextHolder.getContext();
            assertThat(context.roles()).containsExactlyInAnyOrder("EDITOR", "ANALYST");
            assertThat(context.permissions()).containsExactlyInAnyOrder(
                    "log:read", "log:export", "service:create"
            );
        }
    }
}
