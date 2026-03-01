package com.logsmith.core.integration;

import com.logsmith.core.dto.request.CreateServiceRequest;
import com.logsmith.core.dto.request.UpdateServiceRequest;
import com.logsmith.core.dto.response.ServiceResponse;
import com.logsmith.core.entity.LogService;
import com.logsmith.core.entity.Tenant;
import com.logsmith.core.entity.User;
import com.logsmith.core.integration.base.BaseIntegrationTest;
import com.logsmith.core.repository.LogServiceRepository;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ServiceIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private LogServiceRepository logServiceRepository;

    @Disabled
    @Test
    @DisplayName("Create service: persists to DB with correct tenant and fields")
    void createService_persistsToDatabase() {
        CreateServiceRequest request = new CreateServiceRequest("my-service-" + testRunId, "A test service");

        ServiceResponse response = post("/services", request)
                .expectStatus().isCreated()
                .expectBody(ServiceResponse.class)
                .returnResult()
                .getResponseBody();

        assertThat(response).isNotNull();
        assertThat(response.getName()).isEqualTo("my-service-" + testRunId);
        assertThat(response.getDescription()).isEqualTo("A test service");
        assertThat(response.getTenantId()).isEqualTo(testTenant.getId());

        List<LogService> persisted = logServiceRepository.findByTenant(testTenant);
        assertThat(persisted).hasSize(1);
        assertThat(persisted.getFirst().getName()).isEqualTo("my-service-" + testRunId);
        assertThat(persisted.getFirst().getDescription()).isEqualTo("A test service");
        assertThat(persisted.getFirst().getTenant().getId()).isEqualTo(testTenant.getId());
    }

    @Disabled
    @Test
    @DisplayName("Tenant isolation: each tenant only sees their own services")
    void getServices_tenantIsolation() {
        String secondRunId = uniqueId();
        Tenant otherTenant = createTenant("other-org-" + secondRunId);
        User otherUser = createUser(
                "other-user-" + secondRunId + "@test.com",
                "Test", "User",
                otherTenant
        );

        post("/services", new CreateServiceRequest("svc-tenant-a-" + testRunId, "Tenant A service"))
                .expectStatus().isCreated();
        postAs(otherUser.getEmail(), TEST_PASSWORD, "/services", new CreateServiceRequest("svc-tenant-b-" + secondRunId, "Tenant B service"))
                .expectStatus().isCreated();

        // testUser only sees their own service
        get("/services")
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(1)
                .jsonPath("$[0].name").isEqualTo("svc-tenant-a-" + testRunId);

        // otherUser only sees their own service
        getAs(otherUser.getEmail(), TEST_PASSWORD, "/services")
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(1)
                .jsonPath("$[0].name").isEqualTo("svc-tenant-b-" + secondRunId);
    }

    @Disabled
    @Test
    @DisplayName("Create service: duplicate name within same tenant returns 409")
    void createService_duplicateName_returns409() {
        String name = "duplicate-svc-" + testRunId;

        post("/services", new CreateServiceRequest(name, "First")).expectStatus().isCreated();
        post("/services", new CreateServiceRequest(name, "Second")).expectStatus().isEqualTo(409);
    }

    @Disabled
    @Test
    @DisplayName("Security: unauthenticated request to /services returns 401")
    void getServices_unauthenticated_returns401() {
        getUnauthenticated("/services").expectStatus().isUnauthorized();
    }

    @Disabled
    @Test
    @DisplayName("Update service: persists name and description changes to DB")
    void updateService_persistsChangesToDatabase() {
        UUID serviceId = post("/services", new CreateServiceRequest("update-svc-" + testRunId, "Original"))
                .expectStatus().isCreated()
                .expectBody(ServiceResponse.class)
                .returnResult()
                .getResponseBody()
                .getId();

        put("/services/" + serviceId, new UpdateServiceRequest("updated-svc-" + testRunId, "Updated desc"))
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo("updated-svc-" + testRunId)
                .jsonPath("$.description").isEqualTo("Updated desc");

        LogService persisted = logServiceRepository.findLogServiceById(serviceId);
        assertThat(persisted.getName()).isEqualTo("updated-svc-" + testRunId);
        assertThat(persisted.getDescription()).isEqualTo("Updated desc");
    }

    @Disabled
    @Test
    @DisplayName("Delete service: removes entity from DB")
    void deleteService_removesFromDatabase() {
        UUID serviceId = post("/services", new CreateServiceRequest("delete-svc-" + testRunId, "To be deleted"))
                .expectStatus().isCreated()
                .expectBody(ServiceResponse.class)
                .returnResult()
                .getResponseBody()
                .getId();

        delete("/services/" + serviceId).expectStatus().isNoContent();

        assertThat(logServiceRepository.findById(serviceId)).isEmpty();
    }
}
