package com.logsmith.core.unit.base;

import com.logsmith.core.security.TenantContext;
import com.logsmith.core.security.TenantContextHolder;
import com.logsmith.core.security.TenantInfo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.UUID;

@ExtendWith(MockitoExtension.class)
@ActiveProfiles("test")
public abstract class BaseUnitTest {

    protected static final String DEFAULT_KEYCLOAK_USER_ID = UUID.randomUUID().toString();
    protected static final String DEFAULT_KEYCLOAK_TENANT_ID = UUID.randomUUID().toString();
    protected static final String DEFAULT_EMAIL = "test@example.com";
    protected static final String DEFAULT_TENANT_ALIAS = "test-tenant";

    @BeforeEach
    void setUpTenantContext() {
        TenantContext context = new TenantContext(
            DEFAULT_KEYCLOAK_TENANT_ID,
            DEFAULT_TENANT_ALIAS,
            DEFAULT_KEYCLOAK_USER_ID,
            DEFAULT_EMAIL
        );
        TenantContextHolder.setContext(context);
    }

    @AfterEach
    void clearTenantContext() {
        TenantContextHolder.clear();
    }

    protected void setTenantContext(String tenantId, String tenantAlias, String userId, String email) {
        TenantContext context = new TenantContext(tenantId, tenantAlias, userId, email);
        TenantContextHolder.setContext(context);
    }

    protected void setTenantContextWithMultipleTenants(String userId, String email, List<TenantInfo> tenants) {
        String activeTenantId = tenants.isEmpty() ? null : tenants.getFirst().tenantId();
        String activeTenantAlias = tenants.isEmpty() ? null : tenants.getFirst().tenantAlias();
        TenantContext context = new TenantContext(activeTenantId, activeTenantAlias, userId, email, tenants);
        TenantContextHolder.setContext(context);
    }

    protected void clearContext() {
        TenantContextHolder.clear();
    }
}
