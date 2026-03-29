package com.logsmith.core.unit.base;

import com.logsmith.core.security.InternalApiSecurityFilter;
import com.logsmith.shared.security.JwtTenantExtractor;
import com.logsmith.shared.security.PermissionChecker;
import org.junit.jupiter.api.BeforeEach;
import org.keycloak.admin.client.Keycloak;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;

/**
 * Base class for controller unit tests using @WebMvcTest.
 * Security is disabled via @AutoConfigureMockMvc(addFilters = false) in child classes.
 * PermissionChecker is mocked to allow all permissions by default.
 */
@ActiveProfiles("test")
public abstract class BaseControllerTest {

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected JsonMapper jsonMapper;

    @MockitoBean
    protected JwtDecoder jwtDecoder;

    @MockitoBean
    protected Keycloak keycloakAdminClient;

    @MockitoBean(name = "auth")
    protected PermissionChecker permissionChecker;

    @MockitoBean
    protected JwtTenantExtractor jwtTenantExtractor;

    @MockitoBean
    protected InternalApiSecurityFilter internalApiSecurityFilter;

    @BeforeEach
    void setUpPermissions() {
        lenient().when(permissionChecker.hasPermission(anyString())).thenReturn(true);
        lenient().when(permissionChecker.hasAnyPermission(any(String[].class))).thenReturn(true);
        lenient().when(permissionChecker.hasAllPermissions(any(String[].class))).thenReturn(true);
        lenient().when(permissionChecker.isAdmin()).thenReturn(true);
    }
}
