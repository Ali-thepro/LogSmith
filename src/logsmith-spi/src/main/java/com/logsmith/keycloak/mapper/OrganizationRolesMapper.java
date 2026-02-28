package com.logsmith.keycloak.mapper;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.jboss.logging.Logger;
import org.keycloak.models.ClientSessionContext;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.ProtocolMapperModel;
import org.keycloak.models.UserSessionModel;
import org.keycloak.protocol.oidc.mappers.AbstractOIDCProtocolMapper;
import org.keycloak.protocol.oidc.mappers.OIDCAccessTokenMapper;
import org.keycloak.protocol.oidc.mappers.OIDCIDTokenMapper;
import org.keycloak.provider.ProviderConfigProperty;
import org.keycloak.representations.IDToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class OrganizationRolesMapper extends AbstractOIDCProtocolMapper
        implements OIDCAccessTokenMapper, OIDCIDTokenMapper {

    private static final Logger log = Logger.getLogger(OrganizationRolesMapper.class);

    private static final String SECRET_HEADER = "X-Internal-Secret";
    public static final String PROVIDER_ID = "logsmith-organization-roles-mapper";
    private static final String CLAIM_NAME = "organization_roles";
    private static final String CONFIG_CORE_URL = "core.service.url";
    private static final String CONFIG_INTERNAL_SECRET = "core.internal.secret";
    private static final String ENV_CORE_URL = "LOGSMITH_CORE_INTERNAL_URL";
    private static final String ENV_INTERNAL_SECRET = "LOGSMITH_INTERNAL_SECRET";
    private static final String DEFAULT_CORE_URL = "http://host.docker.internal:8080/api";
    private static final String DEFAULT_INTERNAL_SECRET = "dev-internal-secret";

    private static final Gson gson = new Gson();
    private static final Type MAP_TYPE = new TypeToken<Map<String, Map<String, Object>>>() {}.getType();

    private static final OkHttpClient httpClient = new OkHttpClient.Builder()
            .connectTimeout(3, TimeUnit.SECONDS)
            .readTimeout(3, TimeUnit.SECONDS)
            .writeTimeout(3, TimeUnit.SECONDS)
            .build();

    @Override
    public String getDisplayCategory() {
        return TOKEN_MAPPER_CATEGORY;
    }

    @Override
    public String getDisplayType() {
        return "LogSmith Organization Roles";
    }

    @Override
    public String getId() {
        return PROVIDER_ID;
    }

    @Override
    public String getHelpText() {
        return "Adds organization_roles claim with per-tenant roles and permissions";
    }

    @Override
    public List<ProviderConfigProperty> getConfigProperties() {
        return new ArrayList<>();
    }

    @Override
    protected void setClaim(IDToken token, ProtocolMapperModel mappingModel,
                            UserSessionModel userSession, KeycloakSession keycloakSession,
                            ClientSessionContext clientSessionCtx) {
        String userId = userSession.getUser().getId();
        String coreUrl = resolveConfig(ENV_CORE_URL, DEFAULT_CORE_URL);
        String internalSecret = resolveConfig(ENV_INTERNAL_SECRET, DEFAULT_INTERNAL_SECRET);

        Map<String, Map<String, Object>> permissions = fetchPermissions(coreUrl, userId, internalSecret);
        token.getOtherClaims().put(CLAIM_NAME, permissions);
    }

    private String resolveConfig(String envVar, String defaultValue) {
        String envValue = System.getenv(envVar);
        if (envValue != null && !envValue.isBlank()) {
            return envValue.trim();
        }

        // Default
        return defaultValue;
    }

    private Map<String, Map<String, Object>> fetchPermissions(String coreUrl, String keycloakUserId,
                                                                  String internalSecret) {
        String url = coreUrl + keycloakUserId + "/permissions";

        try {
            Request request = new Request.Builder()
                    .url(url)
                    .header(SECRET_HEADER, internalSecret)
                    .get()
                    .build();

            try (Response response = httpClient.newCall(request).execute()) {
                if (response.isSuccessful() && response.body() != null) {
                    String body = response.body().string();
                    Map<String, Map<String, Object>> result = gson.fromJson(body, MAP_TYPE);
                    return result != null ? result : Collections.emptyMap();
                } else {
                    log.warnf("Failed to fetch permissions for user %s: HTTP %d", keycloakUserId, response.code());
                    return Collections.emptyMap();
                }
            }
        } catch (Exception e) {
            log.warnf("Error fetching permissions for user %s from %s: %s", keycloakUserId, url, e.getMessage());
            return Collections.emptyMap();
        }
    }
}
