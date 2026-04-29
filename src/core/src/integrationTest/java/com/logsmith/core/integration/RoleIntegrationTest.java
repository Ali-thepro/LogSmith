package com.logsmith.core.integration;

import com.logsmith.core.dto.request.CreateRoleRequest;
import com.logsmith.core.dto.response.RoleResponse;
import com.logsmith.core.integration.base.BaseIntegrationTest;
import com.logsmith.core.repository.TenantRoleRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class RoleIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private TenantRoleRepository tenantRoleRepository;

    @Test
    @DisplayName("GET /roles/permissions: returns all seeded global permissions")
    void listPermissions_returnsAllSeededPermissions() {
        get("/roles/permissions")
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[?(@.name == 'service:create')]").exists()
                .jsonPath("$[?(@.name == 'alert:read')]").exists()
                .jsonPath("$[?(@.name == 'ingestion_key:revoke')]").exists();
    }

    @Test
    @DisplayName("GET /roles: returns roles for current tenant including ADMIN")
    void listRoles_includesAdminRole() {
        get("/roles")
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[?(@.name == 'ADMIN')]").exists()
                .jsonPath("$[?(@.name == 'ADMIN')].isSystem").isEqualTo(List.of(true));
    }

    @Test
    @DisplayName("POST /roles: creates a custom role and persists it to the DB")
    void createCustomRole_persistsToDatabase() {
        CreateRoleRequest request = new CreateRoleRequest(
                "ANALYST-" + testRunId,
                "Custom analyst role",
                List.of("log:read", "alert:read")
        );

        RoleResponse response = post("/roles", request)
                .expectStatus().isCreated()
                .expectBody(RoleResponse.class)
                .returnResult()
                .getResponseBody();

        assertThat(response).isNotNull();
        assertThat(response.getId()).isNotNull();
        assertThat(response.getName()).isEqualTo("ANALYST-" + testRunId);
        assertThat(response.getIsSystem()).isFalse();

        assertThat(tenantRoleRepository.findById(response.getId())).isPresent();
    }

    @Test
    @DisplayName("DELETE /roles/{id}: deleting a system role returns 403")
    void deleteSystemRole_returns403() {
        UUID adminRoleId = tenantRoleRepository
                .findByTenantAndName(testTenant, "ADMIN")
                .orElseThrow()
                .getId();

        delete("/roles/" + adminRoleId).expectStatus().isForbidden();
    }

    @Test
    @DisplayName("DELETE /roles/{id}: deletes a custom role and removes it from the DB")
    void deleteCustomRole_removesFromDatabase() {
        UUID roleId = post("/roles", new CreateRoleRequest("TEMP-" + testRunId, "Temporary role", List.of()))
                .expectStatus().isCreated()
                .expectBody(RoleResponse.class)
                .returnResult()
                .getResponseBody()
                .getId();

        delete("/roles/" + roleId).expectStatus().isNoContent();

        assertThat(tenantRoleRepository.findById(roleId)).isEmpty();
    }

    @Test
        @DisplayName("POST /roles: duplicate role name within same tenant returns 400")
        void createCustomRole_duplicateName_returns400() {
        String name = "DUPLICATE-" + testRunId;
        post("/roles", new CreateRoleRequest(name, "First", List.of()))
                .expectStatus().isCreated();

        post("/roles", new CreateRoleRequest(name, "Second", List.of()))
                .expectStatus().isEqualTo(400);
    }
}
