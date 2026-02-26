package com.logsmith.core.util;

import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class JwtTestUtils {

    private JwtTestUtils() {}

    /**
     * General JWT builder with extra claims.
     */
    public static Jwt createTestJwt(String userId, String email, Map<String, Object> extraClaims) {
        Map<String, Object> claims = baseClaimsMap(userId, email);
        claims.putAll(extraClaims);
        return buildJwt(claims, Instant.now(), Instant.now().plusSeconds(3600));
    }

    /**
     * Creates a JWT with a single organization
     */
    public static Jwt createTestJwt(String userId, String email, String tenantId, String tenantAlias) {
        Map<String, Object> extra = new HashMap<>();
        if (tenantId != null && tenantAlias != null) {
            extra.put("organization", Map.of(tenantAlias, Map.of("id", tenantId)));
        }
        return createTestJwt(userId, email, extra);
    }

    /**
     * Creates a JWT with custom realm_access roles.
     */
    public static Jwt createTestJwtWithRoles(String userId, String email, List<String> roles) {
        return createTestJwt(userId, email, Map.of("realm_access", Map.of("roles", roles)));
    }

    /**
     * Creates a JWT with no organization and no realm_access claims.
     */
    public static Jwt createTestJwtWithoutOrganization(String userId, String email) {
        return createTestJwt(userId, email, Map.of());
    }

    /**
     * Creates a JWT with two organizations (no RBAC).
     */
    public static Jwt createTestJwtWithMultipleOrganizations(
            String userId, String email,
            String tenantId1, String tenantAlias1,
            String tenantId2, String tenantAlias2) {
        Map<String, Object> organization = new HashMap<>();
        organization.put(tenantAlias1, Map.of("id", tenantId1));
        organization.put(tenantAlias2, Map.of("id", tenantId2));
        return createTestJwt(userId, email, Map.of("organization", organization));
    }

    /**
     * Creates a JWT with a single organization RBAC.
     */
    public static Jwt createTestJwtWithOrgRoles(
            String userId, String email,
            String tenantId, String tenantAlias,
            List<String> roles, List<String> permissions) {
        Map<String, Object> organization = new HashMap<>();
        organization.put(tenantAlias, Map.of("id", tenantId));

        Map<String, Object> orgRoles = new HashMap<>();
        orgRoles.put(tenantId, Map.of("roles", roles, "permissions", permissions));

        Map<String, Object> extraClaims = new HashMap<>();
        extraClaims.put("organization", organization);
        extraClaims.put("organization_roles", orgRoles);

        return createTestJwt(userId, email, extraClaims);
    }

    /**
     * Creates a JWT with two organizations, each with their own RBAC (roles + permissions).
     */
    public static Jwt createTestJwtWithMultipleOrgRoles(
            String userId, String email,
            String tenantId1, String tenantAlias1, List<String> roles1, List<String> permissions1,
            String tenantId2, String tenantAlias2, List<String> roles2, List<String> permissions2) {
        Map<String, Object> organization = new HashMap<>();
        organization.put(tenantAlias1, Map.of("id", tenantId1));
        organization.put(tenantAlias2, Map.of("id", tenantId2));

        Map<String, Object> orgRoles = new HashMap<>();
        orgRoles.put(tenantId1, Map.of("roles", roles1, "permissions", permissions1));
        orgRoles.put(tenantId2, Map.of("roles", roles2, "permissions", permissions2));

        Map<String, Object> extraClaims = new HashMap<>();
        extraClaims.put("organization", organization);
        extraClaims.put("organization_roles", orgRoles);

        return createTestJwt(userId, email, extraClaims);
    }


    private static Map<String, Object> baseClaimsMap(String userId, String email) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("sub", userId);
        claims.put("email", email);
        claims.put("iss", "http://localhost:8180/realms/logsmith");
        return claims;
    }

    private static Jwt buildJwt(Map<String, Object> claims, Instant issuedAt, Instant expiresAt) {
        Map<String, Object> headers = Map.of("alg", "RS256", "typ", "JWT");
        return new Jwt("test-token-value", issuedAt, expiresAt, headers, claims);
    }
}
