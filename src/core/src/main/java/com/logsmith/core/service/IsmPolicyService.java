package com.logsmith.core.service;

import com.logsmith.core.entity.Tenant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.opensearch.client.RestClient;
import org.opensearch.client.Request;
import org.opensearch.client.Response;
import org.opensearch.client.ResponseException;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.InputStream;

@Slf4j
@Service
@RequiredArgsConstructor
public class IsmPolicyService {

    private final RestClient restClient;
    private final JsonMapper jsonMapper;

    public void createPolicy(Tenant tenant) {
        String policyId = policyId(tenant.getId().toString());
        String indexPattern = indexPattern(tenant.getKeycloakOrgId());
        int retentionDays = tenant.getHotRetentionDays() != null ? tenant.getHotRetentionDays() : 7;

        String policyJson = buildPolicyJson(tenant.getAlias(), retentionDays, indexPattern);

        try {
            Request request = new Request("PUT", "/_plugins/_ism/policies/" + policyId);
            request.setJsonEntity(policyJson);
            restClient.performRequest(request);
            log.info("Created ISM policy {} for tenant {} ({}d retention)", policyId, tenant.getAlias(), retentionDays);

            attachPolicyToExistingIndices(policyId, indexPattern);
        } catch (Exception e) {
            log.error("Failed to create ISM policy for tenant {}: {}", tenant.getId(), e.getMessage());
        }
    }

    public void updatePolicy(Tenant tenant) {
        String policyId = policyId(tenant.getId().toString());
        String indexPattern = indexPattern(tenant.getKeycloakOrgId());
        int retentionDays = tenant.getHotRetentionDays() != null ? tenant.getHotRetentionDays() : 7;

        try {
            Request getRequest = new Request("GET", "/_plugins/_ism/policies/" + policyId);
            Response getResponse = restClient.performRequest(getRequest);

            long seqNo;
            long primaryTerm;
            try (InputStream is = getResponse.getEntity().getContent()) {
                JsonNode root = jsonMapper.readTree(is);
                seqNo = root.get("_seq_no").asLong();
                primaryTerm = root.get("_primary_term").asLong();
            }

            String policyJson = buildPolicyJson(tenant.getAlias(), retentionDays, indexPattern);
            Request putRequest = new Request("PUT",
                    "/_plugins/_ism/policies/" + policyId + "?if_seq_no=" + seqNo + "&if_primary_term=" + primaryTerm);
            putRequest.setJsonEntity(policyJson);
            restClient.performRequest(putRequest);

            log.info("Updated ISM policy {} for tenant {} ({}d retention)", policyId, tenant.getAlias(), retentionDays);

            attachPolicyToExistingIndices(policyId, indexPattern);
        } catch (Exception e) {
            log.error("Failed to update ISM policy for tenant {}: {}", tenant.getId(), e.getMessage());
        }
    }

    public void deletePolicy(Tenant tenant) {
        String policyId = policyId(tenant.getId().toString());
        String indexPattern = indexPattern(tenant.getKeycloakOrgId());

        try {
            Request removeRequest = new Request("POST", "/_plugins/_ism/remove/" + indexPattern);
            removeRequest.setJsonEntity("{\"policy_id\": \"" + policyId + "\"}");
            restClient.performRequest(removeRequest);
        } catch (ResponseException e) {
            if (e.getResponse().getStatusLine().getStatusCode() != 404) {
                log.warn("Failed to remove ISM policy from indices: {}", e.getMessage());
            }
        } catch (Exception e) {
            log.warn("Failed to remove ISM policy from indices: {}", e.getMessage());
        }

        try {
            Request deleteRequest = new Request("DELETE", "/_plugins/_ism/policies/" + policyId);
            restClient.performRequest(deleteRequest);
            log.info("Deleted ISM policy {} for tenant {}", policyId, tenant.getAlias());
        } catch (ResponseException e) {
            if (e.getResponse().getStatusLine().getStatusCode() != 404) {
                log.warn("Failed to delete ISM policy {}: {}", policyId, e.getMessage());
            }
        } catch (Exception e) {
            log.error("Failed to delete ISM policy {}: {}", policyId, e.getMessage());
        }
    }

    public boolean policyExists(String tenantId) {
        try {
            Request request = new Request("GET", "/_plugins/_ism/policies/retention-" + tenantId);
            restClient.performRequest(request);
            return true;
        } catch (ResponseException e) {
            return false;
        } catch (Exception e) {
            log.warn("Failed to check ISM policy existence for tenant {}: {}", tenantId, e.getMessage());
            return false;
        }
    }

    private void attachPolicyToExistingIndices(String policyId, String indexPattern) {
        try {
            Request request = new Request("POST", "/_plugins/_ism/add/" + indexPattern);
            request.setJsonEntity("{\"policy_id\": \"" + policyId + "\"}");
            restClient.performRequest(request);
        } catch (ResponseException e) {
            if (e.getResponse().getStatusLine().getStatusCode() != 404) {
                log.warn("Failed to attach ISM policy to existing indices: {}", e.getMessage());
            }
        } catch (Exception e) {
            log.warn("Failed to attach ISM policy to existing indices: {}", e.getMessage());
        }
    }

    private String buildPolicyJson(String tenantAlias, int retentionDays, String indexPattern) {
        return """
                {
                  "policy": {
                    "description": "Log retention for tenant %s - %d days",
                    "default_state": "hot",
                    "states": [
                      {
                        "name": "hot",
                        "actions": [],
                        "transitions": [
                          {
                            "state_name": "delete",
                            "conditions": {
                              "min_index_age": "%dd"
                            }
                          }
                        ]
                      },
                      {
                        "name": "delete",
                        "actions": [{ "delete": {} }],
                        "transitions": []
                      }
                    ],
                    "ism_template": [
                      {
                        "index_patterns": ["%s"],
                        "priority": 100
                      }
                    ]
                  }
                }
                """.formatted(tenantAlias, retentionDays, retentionDays, indexPattern);
    }

    private String policyId(String tenantId) {
        return "retention-" + tenantId;
    }

    private String indexPattern(String keycloakOrgId) {
        return "logs-" + keycloakOrgId + "-*";
    }
}
