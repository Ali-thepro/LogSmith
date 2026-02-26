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
    private static final String DEFAULT_CORE_URL = "http://core:8081";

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
        coreUrlProperty.setHelpText("Base URL of the LogSmith Core service (e.g., http://core:8081)");
        coreUrlProperty.setType(ProviderConfigProperty.STRING_TYPE);
        coreUrlProperty.setDefaultValue(DEFAULT_CORE_URL);
        CONFIG_PROPERTIES.add(coreUrlProperty);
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
        String coreUrl = mappingModel.getConfig() != null
                ? mappingModel.getConfig().getOrDefault(CONFIG_CORE_URL, DEFAULT_CORE_URL)
                : DEFAULT_CORE_URL;

        Map<String, Map<String, Object>> permissions = fetchPermissions(coreUrl, userId);
        token.getOtherClaims().put(CLAIM_NAME, permissions);
    }

    private Map<String, Map<String, Object>> fetchPermissions(String coreUrl, String keycloakUserId) {
        String url = coreUrl + "/internal/users/" + keycloakUserId + "/permissions";

        try {
            Request request = new Request.Builder()
                    .url(url)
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
