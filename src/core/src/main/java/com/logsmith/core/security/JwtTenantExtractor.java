package com.logsmith.core.security;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Component
public class JwtTenantExtractor implements Converter<Jwt, AbstractAuthenticationToken> {

    public static final String TENANT_HEADER = "X-Tenant-Id";
    private static final String CLAIM_ORGANIZATION = "organization";
    private static final String CLAIM_ORGANIZATION_ROLES = "organization_roles";
    private static final String CLAIM_EMAIL = "email";
    private static final String CLAIM_SUB = "sub";
    private static final String CLAIM_REALM_ACCESS = "realm_access";
    private static final String CLAIM_ROLES = "roles";

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Collection<GrantedAuthority> authorities = extractAuthorities(jwt);
        TenantContext tenantContext = extractTenantContext(jwt);

        TenantContextHolder.setContext(tenantContext);

        log.debug("Extracted tenant context: tenantId={}, userId={}, email={}, totalTenants={}, roles={}, permissions={}",
                tenantContext.tenantId(), tenantContext.userId(), tenantContext.email(),
                tenantContext.tenants().size(), tenantContext.roles(), tenantContext.permissions().size());

        return new JwtAuthenticationToken(jwt, authorities);
    }

    private TenantContext extractTenantContext(Jwt jwt) {
        String userId = jwt.getClaimAsString(CLAIM_SUB);
        String email = jwt.getClaimAsString(CLAIM_EMAIL);

        List<TenantInfo> tenants = extractAllTenants(jwt);

        String activeTenantId = null;
        String activeTenantAlias = null;

        String requestedTenantId = getRequestedTenantId();

        if (requestedTenantId != null) {
            TenantInfo requestedTenant = tenants.stream()
                    .filter(t -> t.tenantId().equals(requestedTenantId))
                    .findFirst()
                    .orElse(null);

            if (requestedTenant != null) {
                activeTenantId = requestedTenant.tenantId();
                activeTenantAlias = requestedTenant.tenantAlias();
                log.debug("Using tenant from X-Tenant-Id header: {}", activeTenantId);
            } else {
                log.warn("User {} requested tenant {} but does not belong to it. Falling back to default.",
                        userId, requestedTenantId);
            }
        }

        // Fall back if no header provided
        if (activeTenantId == null && !tenants.isEmpty()) {
            TenantInfo firstTenant = tenants.getFirst();
            activeTenantId = firstTenant.tenantId();
            activeTenantAlias = firstTenant.tenantAlias();
        }

        // Extract roles and permissions for the active tenant
        List<String> roles = Collections.emptyList();
        Set<String> permissions = Collections.emptySet();

        if (activeTenantId != null) {
            Map<String, Object> orgRolesForTenant = extractOrganizationRoles(jwt, activeTenantId);
            if (orgRolesForTenant != null) {
                roles = extractRolesFromOrgClaim(orgRolesForTenant);
                permissions = extractPermissionsFromOrgClaim(orgRolesForTenant);
            }
        }

        return new TenantContext(activeTenantId, activeTenantAlias, userId, email, tenants, roles, permissions);
    }

    private String getRequestedTenantId() {
        try {
            ServletRequestAttributes attributes =
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes != null) {
                HttpServletRequest request = attributes.getRequest();
                String tenantId = request.getHeader(TENANT_HEADER);
                if (tenantId != null && !tenantId.isBlank()) {
                    return tenantId.trim();
                }
            }
        } catch (Exception e) {
            log.debug("Could not get tenant from request header: {}", e.getMessage());
        }
        return null;
    }

    private List<TenantInfo> extractAllTenants(Jwt jwt) {
        Map<String, Object> orgClaim = jwt.getClaim(CLAIM_ORGANIZATION);
        if (orgClaim == null || orgClaim.isEmpty()) {
            return Collections.emptyList();
        }

        List<TenantInfo> tenants = new ArrayList<>();

        for (Map.Entry<String, Object> orgEntry : orgClaim.entrySet()) {
            String tenantAlias = orgEntry.getKey();
            String tenantId = null;

            if (orgEntry.getValue() instanceof Map<?, ?> orgDetails) {
                Object idValue = orgDetails.get("id");
                if (idValue != null) {
                    tenantId = idValue.toString();
                }
            }

            if (tenantId != null && tenantAlias != null) {
                tenants.add(new TenantInfo(tenantId, tenantAlias));
            }
        }

        return tenants;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> extractOrganizationRoles(Jwt jwt, String tenantId) {
        Map<String, Object> orgRolesClaim = jwt.getClaim(CLAIM_ORGANIZATION_ROLES);
        if (orgRolesClaim == null) {
            return null;
        }

        Object tenantRoles = orgRolesClaim.get(tenantId);
        if (tenantRoles instanceof Map<?, ?> rolesMap) {
            return (Map<String, Object>) rolesMap;
        }

        return null;
    }

    @SuppressWarnings("unchecked")
    private List<String> extractRolesFromOrgClaim(Map<String, Object> orgRoles) {
        Object rolesObj = orgRoles.get("roles");
        if (rolesObj instanceof List<?> rolesList) {
            return ((List<Object>) rolesList).stream()
                    .map(Object::toString)
                    .toList();
        }
        return Collections.emptyList();
    }

    @SuppressWarnings("unchecked")
    private Set<String> extractPermissionsFromOrgClaim(Map<String, Object> orgRoles) {
        Object permsObj = orgRoles.get("permissions");
        if (permsObj instanceof List<?> permsList) {
            Set<String> permissions = new HashSet<>();
            for (Object perm : permsList) {
                permissions.add(perm.toString());
            }
            return permissions;
        }
        return Collections.emptySet();
    }

    private Collection<GrantedAuthority> extractAuthorities(Jwt jwt) {
        List<GrantedAuthority> authorities = new ArrayList<>();

        Map<String, Object> realmAccess = jwt.getClaim(CLAIM_REALM_ACCESS);
        if (realmAccess != null) {
            Object rolesObj = realmAccess.get(CLAIM_ROLES);
            if (rolesObj instanceof List<?> roles) {
                for (Object role : roles) {
                    authorities.add(new SimpleGrantedAuthority("ROLE_" + role.toString().toUpperCase()));
                }
            }
        }

        return authorities;
    }
}
