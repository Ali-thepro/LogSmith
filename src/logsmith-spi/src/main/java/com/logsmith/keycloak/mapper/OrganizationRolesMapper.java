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

    public static final String PROVIDER_ID = "logsmith-organization-roles-mapper";
    private static final String CLAIM_NAME = "organization_roles";
    private static final String CONFIG_CORE_URL = "core.service.url";
    private static final String CONFIG_INTERNAL_SECRET = "core.internal.secret";

    // Environment variable names (matching Keycloak SPI convention)
    private static final String ENV_CORE_URL = "LOGSMITH_CORE_INTERNAL_URL";
    private static final String ENV_INTERNAL_SECRET = "LOGSMITH_INTERNAL_SECRET";

    // Default: localhost for local dev (env vars override for Docker/CI)
    private static final String DEFAULT_CORE_URL = "http://host.docker.internal:8080/api";
    private static final String DEFAULT_INTERNAL_SECRET = "dev-internal-secret";

    private static final Gson gson = new Gson();
    private static final Type MAP_TYPE = new TypeToken<Map<String, Map<String, Object>>>() {}.getType();

    private static final OkHttpClient httpClient = new OkHttpClient.Builder()
            .connectTimeout(3, TimeUnit.SECONDS)
            .readTimeout(3, TimeUnit.SECONDS)
            .writeTimeout(3, TimeUnit.SECONDS)
            .build();

    private static final List<ProviderConfigProperty> CONFIG_PROPERTIES = new ArrayList<>();

    static {
        ProviderConfigProperty coreUrlProperty = new ProviderConfigProperty();
        coreUrlProperty.setName(CONFIG_CORE_URL);
        coreUrlProperty.setLabel("Core Service URL");
        coreUrlProperty.setHelpText(
                "Base URL for Core's internal API. Overridden by LOGSMITH_CORE_INTERNAL_URL env var. "
                + "For Docker: http://gateway:8080/api, Local: http://localhost:8080/api");
        coreUrlProperty.setType(ProviderConfigProperty.STRING_TYPE);
        coreUrlProperty.setDefaultValue(DEFAULT_CORE_URL);
        CONFIG_PROPERTIES.add(coreUrlProperty);

        ProviderConfigProperty secretProperty = new ProviderConfigProperty();
        secretProperty.setName(CONFIG_INTERNAL_SECRET);
        secretProperty.setLabel("Internal API Secret");
        secretProperty.setHelpText(
                "Shared secret for authenticating with Core's internal API. "
                + "Overridden by LOGSMITH_INTERNAL_SECRET env var.");
        secretProperty.setType(ProviderConfigProperty.STRING_TYPE);
        secretProperty.setDefaultValue(DEFAULT_INTERNAL_SECRET);
        secretProperty.setSecret(true);
        CONFIG_PROPERTIES.add(secretProperty);
    }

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
        return "Adds organization_roles claim with per-tenant roles and permissions from LogSmith Core";
    }

    @Override
    public List<ProviderConfigProperty> getConfigProperties() {
        return CONFIG_PROPERTIES;
    }

    @Override
    protected void setClaim(IDToken token, ProtocolMapperModel mappingModel,
                            UserSessionModel userSession, KeycloakSession keycloakSession,
                            ClientSessionContext clientSessionCtx) {
        String userId = userSession.getUser().getId();
        String coreUrl = resolveConfig(ENV_CORE_URL, CONFIG_CORE_URL, mappingModel, DEFAULT_CORE_URL);
        String internalSecret = resolveConfig(ENV_INTERNAL_SECRET, CONFIG_INTERNAL_SECRET, mappingModel, DEFAULT_INTERNAL_SECRET);

        Map<String, Map<String, Object>> permissions = fetchPermissions(coreUrl, userId, internalSecret);
        token.getOtherClaims().put(CLAIM_NAME, permissions);
    }

    /**
     * Resolves config value with priority: env var > mapper config > default.
     * This matches how LogsmithEventListenerProviderFactory uses KC_SPI_* env vars.
     */
    private String resolveConfig(String envVar, String configKey,
                                 ProtocolMapperModel mappingModel, String defaultValue) {
        // 1. Environment variable (highest priority — for Docker/CI)
        String envValue = System.getenv(envVar);
        if (envValue != null && !envValue.isBlank()) {
            return envValue.trim();
        }

        // 2. Mapper config from realm JSON
        Map<String, String> config = mappingModel.getConfig();
        if (config != null) {
            String configValue = config.get(configKey);
            if (configValue != null && !configValue.isBlank()) {
                return configValue.trim();
            }
        }

        // 3. Default
        return defaultValue;
    }

    private Map<String, Map<String, Object>> fetchPermissions(String coreUrl, String keycloakUserId,
                                                                  String internalSecret) {
        String url = coreUrl + "/internal/users/" + keycloakUserId + "/permissions";

        try {
            Request request = new Request.Builder()
                    .url(url)
                    .header("X-Internal-Secret", internalSecret)
                    .get()
                    .build();

            try (Response response = httpClient.newCall(request).execute()) {
                if (response.isSuccessful() && response.body() != null) {
                    String body = response.body().string();
                    Map<String, Map<String, Object>> result = gson.fromJson(body, MAP_TYPE);
                    log.debugf("Fetched permissions for user %s: %d tenants", keycloakUserId,
                            result != null ? result.size() : 0);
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
