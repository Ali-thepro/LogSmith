package com.logsmith.core.unit.security;

import com.logsmith.shared.security.JwtTenantExtractor;
import com.logsmith.shared.security.TenantContext;
import com.logsmith.shared.security.TenantContextHolder;
import com.logsmith.shared.security.TenantInfo;
import com.logsmith.core.util.JwtTestUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import tools.jackson.databind.json.JsonMapper;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("JwtTenantExtractor Tests")
class JwtTenantExtractorTest {

    private JwtTenantExtractor jwtTenantExtractor;

    @BeforeEach
    void setUp() {
        jwtTenantExtractor = new JwtTenantExtractor(new JsonMapper());
    }

    @AfterEach
    void tearDown() {
        TenantContextHolder.clear();
        RequestContextHolder.resetRequestAttributes();
    }

    private void setTenantHeader(String tenantId) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(JwtTenantExtractor.TENANT_HEADER, tenantId);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    @Nested
    @DisplayName("convert() - Tenant Context Extraction")
    class TenantContextExtractionTests {

        @Test
        @DisplayName("should extract full tenant context from JWT")
        void convert_ExtractsFullTenantContext() {
            // Given
            String userId = UUID.randomUUID().toString();
            String email = "user@example.com";
            String tenantId = UUID.randomUUID().toString();
            String tenantAlias = "test-tenant";

            Jwt jwt = JwtTestUtils.createTestJwt(userId, email, tenantId, tenantAlias);

            // When
            AbstractAuthenticationToken token = jwtTenantExtractor.convert(jwt);

            // Then
            TenantContext context = TenantContextHolder.getContext();
            assertThat(context.userId()).isEqualTo(userId);
            assertThat(context.email()).isEqualTo(email);
            assertThat(context.tenantId()).isEqualTo(tenantId);
            assertThat(context.tenantAlias()).isEqualTo(tenantAlias);
            assertThat(context.isAuthenticated()).isTrue();
            assertThat(context.hasTenant()).isTrue();
        }

        @Test
        @DisplayName("should extract user ID from sub claim")
        void convert_ExtractsUserId() {
            // Given
            String userId = UUID.randomUUID().toString();
            Jwt jwt = JwtTestUtils.createTestJwtWithoutOrganization(userId, "user@example.com");

            // When
            jwtTenantExtractor.convert(jwt);

            // Then
            TenantContext context = TenantContextHolder.getContext();
            assertThat(context.userId()).isEqualTo(userId);
        }

        @Test
        @DisplayName("should extract email from email claim")
        void convert_ExtractsEmail() {
            // Given
            String email = "test@example.com";
            Jwt jwt = JwtTestUtils.createTestJwtWithoutOrganization("user-id", email);

            // When
            jwtTenantExtractor.convert(jwt);

            // Then
            TenantContext context = TenantContextHolder.getContext();
            assertThat(context.email()).isEqualTo(email);
        }

        @Test
        @DisplayName("should handle missing organization claim")
        void convert_MissingOrganization_SetsNullTenant() {
            // Given
            String userId = UUID.randomUUID().toString();
            Jwt jwt = JwtTestUtils.createTestJwtWithoutOrganization(userId, "user@example.com");

            // When
            jwtTenantExtractor.convert(jwt);

            // Then
            TenantContext context = TenantContextHolder.getContext();
            assertThat(context.tenantId()).isNull();
            assertThat(context.tenantAlias()).isNull();
            assertThat(context.hasTenant()).isFalse();
            assertThat(context.isAuthenticated()).isTrue();
        }

        @Test
        @DisplayName("should use first organization when multiple present")
        void convert_MultipleOrganizations_UsesFirst() {
            // Given
            String userId = UUID.randomUUID().toString();
            String tenantId1 = UUID.randomUUID().toString();
            String tenantId2 = UUID.randomUUID().toString();

            Jwt jwt = JwtTestUtils.createTestJwtWithMultipleOrganizations(
                    userId, "user@example.com",
                    tenantId1, "tenant-1",
                    tenantId2, "tenant-2"
            );

            // When
            jwtTenantExtractor.convert(jwt);

            // Then
            TenantContext context = TenantContextHolder.getContext();
            assertThat(context.tenantId()).isIn(tenantId1, tenantId2);
            assertThat(context.tenantAlias()).isIn("tenant-1", "tenant-2");
        }

        @Test
        @DisplayName("should extract all organizations from JWT")
        void convert_MultipleOrganizations_ExtractsAll() {
            // Given
            String userId = UUID.randomUUID().toString();
            String tenantId1 = UUID.randomUUID().toString();
            String tenantId2 = UUID.randomUUID().toString();

            Jwt jwt = JwtTestUtils.createTestJwtWithMultipleOrganizations(
                    userId, "user@example.com",
                    tenantId1, "tenant-1",
                    tenantId2, "tenant-2"
            );

            // When
            jwtTenantExtractor.convert(jwt);

            // Then
            TenantContext context = TenantContextHolder.getContext();
            assertThat(context.tenants()).hasSize(2);
            assertThat(context.hasMultipleTenants()).isTrue();

            List<String> tenantIds = context.tenants().stream()
                    .map(TenantInfo::tenantId)
                    .toList();
            assertThat(tenantIds).containsExactlyInAnyOrder(tenantId1, tenantId2);
        }

        @Test
        @DisplayName("should return empty tenants list when no organization claim")
        void convert_NoOrganization_EmptyTenantsList() {
            // Given
            String userId = UUID.randomUUID().toString();
            Jwt jwt = JwtTestUtils.createTestJwtWithoutOrganization(userId, "user@example.com");

            // When
            jwtTenantExtractor.convert(jwt);

            // Then
            TenantContext context = TenantContextHolder.getContext();
            assertThat(context.tenants()).isEmpty();
            assertThat(context.hasMultipleTenants()).isFalse();
        }

        @Test
        @DisplayName("should populate tenants list for single organization")
        void convert_SingleOrganization_PopulatesTenantsList() {
            // Given
            String userId = UUID.randomUUID().toString();
            String tenantId = UUID.randomUUID().toString();
            String tenantAlias = "single-tenant";

            Jwt jwt = JwtTestUtils.createTestJwt(userId, "user@example.com", tenantId, tenantAlias);

            // When
            jwtTenantExtractor.convert(jwt);

            // Then
            TenantContext context = TenantContextHolder.getContext();
            assertThat(context.tenants()).hasSize(1);
            assertThat(context.tenants().getFirst().tenantId()).isEqualTo(tenantId);
            assertThat(context.tenants().getFirst().tenantAlias()).isEqualTo(tenantAlias);
            assertThat(context.hasMultipleTenants()).isFalse();
        }
    }

    @Nested
    @DisplayName("convert() - Authority Extraction")
    class AuthorityExtractionTests {

        @Test
        @DisplayName("should extract roles as authorities")
        void convert_ExtractsRolesAsAuthorities() {
            // Given
            String userId = UUID.randomUUID().toString();
            List<String> roles = List.of("admin", "user");
            Jwt jwt = JwtTestUtils.createTestJwtWithRoles(userId, "user@example.com", roles);

            // When
            AbstractAuthenticationToken token = jwtTenantExtractor.convert(jwt);

            // Then
            Collection<GrantedAuthority> authorities = token.getAuthorities();
            assertThat(authorities)
                    .extracting(GrantedAuthority::getAuthority)
                    .contains("ROLE_ADMIN", "ROLE_USER");
        }

        @Test
        @DisplayName("should return empty authorities when no realm_access")
        void convert_NoRealmAccess_EmptyAuthorities() {
            // Given
            Jwt jwt = JwtTestUtils.createTestJwtWithoutOrganization("user-id", "user@example.com");

            // When
            AbstractAuthenticationToken token = jwtTenantExtractor.convert(jwt);

            // Then
            assertThat(token.getAuthorities()).isEmpty();
        }

        @Test
        @DisplayName("should uppercase role names")
        void convert_UppercasesRoleNames() {
            // Given
            List<String> roles = List.of("admin", "MANAGER", "User");
            Jwt jwt = JwtTestUtils.createTestJwtWithRoles("user-id", "user@example.com", roles);

            // When
            AbstractAuthenticationToken token = jwtTenantExtractor.convert(jwt);

            // Then
            Collection<GrantedAuthority> authorities = token.getAuthorities();
            assertThat(authorities)
                    .extracting(GrantedAuthority::getAuthority)
                    .containsExactlyInAnyOrder("ROLE_ADMIN", "ROLE_MANAGER", "ROLE_USER");
        }
    }

    @Nested
    @DisplayName("convert() - Return Value")
    class ReturnValueTests {

        @Test
        @DisplayName("should return JwtAuthenticationToken")
        void convert_ReturnsJwtAuthenticationToken() {
            // Given
            Jwt jwt = JwtTestUtils.createTestJwt("user-id", "user@example.com", "tenant-id", "tenant-alias");

            // When
            AbstractAuthenticationToken token = jwtTenantExtractor.convert(jwt);

            // Then
            assertThat(token).isInstanceOf(JwtAuthenticationToken.class);
        }

        @Test
        @DisplayName("should include JWT in authentication token")
        void convert_IncludesJwtInToken() {
            // Given
            Jwt jwt = JwtTestUtils.createTestJwt("user-id", "user@example.com", "tenant-id", "tenant-alias");

            // When
            AbstractAuthenticationToken token = jwtTenantExtractor.convert(jwt);

            // Then
            JwtAuthenticationToken jwtToken = (JwtAuthenticationToken) token;
            assertThat(jwtToken.getToken()).isEqualTo(jwt);
        }
    }

    @Nested
    @DisplayName("convert() - X-Tenant-Id Header")
    class TenantHeaderTests {

        @Test
        @DisplayName("should use tenant from X-Tenant-Id header when user belongs to it")
        void convert_WithValidTenantHeader_UsesTenantFromHeader() {
            // Given
            String userId = UUID.randomUUID().toString();
            String tenantId1 = UUID.randomUUID().toString();
            String tenantId2 = UUID.randomUUID().toString();

            Jwt jwt = JwtTestUtils.createTestJwtWithMultipleOrganizations(
                    userId, "user@example.com",
                    tenantId1, "tenant-1",
                    tenantId2, "tenant-2"
            );

            // Set the header to request the SECOND tenant
            setTenantHeader(tenantId2);

            // When
            jwtTenantExtractor.convert(jwt);

            // Then
            TenantContext context = TenantContextHolder.getContext();
            assertThat(context.tenantId()).isEqualTo(tenantId2);
            assertThat(context.tenantAlias()).isEqualTo("tenant-2");
            // All tenants should still be in the list
            assertThat(context.tenants()).hasSize(2);
        }

        @Test
        @DisplayName("should ignore X-Tenant-Id header when user does not belong to tenant")
        void convert_WithInvalidTenantHeader_IgnoresHeaderAndUsesDefault() {
            // Given
            String userId = UUID.randomUUID().toString();
            String tenantId1 = UUID.randomUUID().toString();
            String tenantId2 = UUID.randomUUID().toString();
            String invalidTenantId = UUID.randomUUID().toString(); // User doesn't belong to this

            Jwt jwt = JwtTestUtils.createTestJwtWithMultipleOrganizations(
                    userId, "user@example.com",
                    tenantId1, "tenant-1",
                    tenantId2, "tenant-2"
            );

            // Set header to a tenant the user does NOT belong to
            setTenantHeader(invalidTenantId);

            // When
            jwtTenantExtractor.convert(jwt);

            // Then - should fall back to default (first tenant)
            TenantContext context = TenantContextHolder.getContext();
            assertThat(context.tenantId()).isIn(tenantId1, tenantId2);
            assertThat(context.tenantId()).isNotEqualTo(invalidTenantId);
        }

        @Test
        @DisplayName("should use default tenant when no X-Tenant-Id header is present")
        void convert_WithoutTenantHeader_UsesDefaultTenant() {
            // Given
            String userId = UUID.randomUUID().toString();
            String tenantId1 = UUID.randomUUID().toString();
            String tenantId2 = UUID.randomUUID().toString();

            Jwt jwt = JwtTestUtils.createTestJwtWithMultipleOrganizations(
                    userId, "user@example.com",
                    tenantId1, "tenant-1",
                    tenantId2, "tenant-2"
            );

            // No header set

            // When
            jwtTenantExtractor.convert(jwt);

            // Then - should use default (first from JWT)
            TenantContext context = TenantContextHolder.getContext();
            assertThat(context.tenantId()).isIn(tenantId1, tenantId2);
            assertThat(context.tenants()).hasSize(2);
        }

        @Test
        @DisplayName("should ignore blank X-Tenant-Id header")
        void convert_WithBlankTenantHeader_UsesDefaultTenant() {
            // Given
            String userId = UUID.randomUUID().toString();
            String tenantId = UUID.randomUUID().toString();

            Jwt jwt = JwtTestUtils.createTestJwt(userId, "user@example.com", tenantId, "tenant");

            setTenantHeader("   "); // Blank header

            // When
            jwtTenantExtractor.convert(jwt);

            // Then - should use default
            TenantContext context = TenantContextHolder.getContext();
            assertThat(context.tenantId()).isEqualTo(tenantId);
        }

        @Test
        @DisplayName("should work with single tenant and matching header")
        void convert_SingleTenantWithMatchingHeader_UsesTenant() {
            // Given
            String userId = UUID.randomUUID().toString();
            String tenantId = UUID.randomUUID().toString();
            String tenantAlias = "single-tenant";

            Jwt jwt = JwtTestUtils.createTestJwt(userId, "user@example.com", tenantId, tenantAlias);

            setTenantHeader(tenantId);

            // When
            jwtTenantExtractor.convert(jwt);

            // Then
            TenantContext context = TenantContextHolder.getContext();
            assertThat(context.tenantId()).isEqualTo(tenantId);
            assertThat(context.tenantAlias()).isEqualTo(tenantAlias);
        }

        @Test
        @DisplayName("should handle no tenants in JWT with header gracefully")
        void convert_NoTenantsInJwtWithHeader_HandlesGracefully() {
            // Given
            String userId = UUID.randomUUID().toString();
            Jwt jwt = JwtTestUtils.createTestJwtWithoutOrganization(userId, "user@example.com");

            setTenantHeader("some-tenant-id");

            // When
            jwtTenantExtractor.convert(jwt);

            // Then - no tenant should be set
            TenantContext context = TenantContextHolder.getContext();
            assertThat(context.tenantId()).isNull();
            assertThat(context.tenants()).isEmpty();
        }
    }
}
