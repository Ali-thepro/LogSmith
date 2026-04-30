package com.logsmith.core.integration;

import com.logsmith.core.dto.request.CreateParserProfileRequest;
import com.logsmith.core.dto.request.CreateServiceRequest;
import com.logsmith.core.dto.request.UpdateParserProfileRequest;
import com.logsmith.core.dto.response.ParserProfileResponse;
import com.logsmith.core.dto.response.ServiceResponse;
import com.logsmith.core.entity.Tenant;
import com.logsmith.core.entity.User;
import com.logsmith.core.integration.base.BaseIntegrationTest;
import com.logsmith.core.repository.ParserProfileRepository;
import com.logsmith.parser.model.LogFormat;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ParserProfileIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private ParserProfileRepository parserProfileRepository;

    private UUID createService(String name) {
        return post("/services", new CreateServiceRequest(name, "parser test service"))
                .expectStatus().isCreated()
                .expectBody(ServiceResponse.class)
                .returnResult()
                .getResponseBody()
                .getId();
    }

    private CreateParserProfileRequest minimalRequest(UUID serviceId, String name) {
        return CreateParserProfileRequest.builder()
                .serviceId(serviceId)
                .name(name)
                .format(LogFormat.JSON)
                .build();
    }

    @Test
    @DisplayName("Create parser profile: persists to DB with correct fields and version 1")
    void createParserProfile_persistsToDatabase() {
        UUID serviceId = createService("svc-create-parser-" + testRunId);

        ParserProfileResponse response = post("/parser-profiles", minimalRequest(serviceId, "parser-" + testRunId))
                .expectStatus().isCreated()
                .expectBody(ParserProfileResponse.class)
                .returnResult()
                .getResponseBody();

        assertThat(response).isNotNull();
        assertThat(response.getId()).isNotNull();
        assertThat(response.getName()).isEqualTo("parser-" + testRunId);
        assertThat(response.getVersion()).isEqualTo(1);
        assertThat(response.getFormat()).isEqualTo(LogFormat.JSON);
        assertThat(response.getServiceId()).isEqualTo(serviceId);

        assertThat(parserProfileRepository.findById(response.getId())).isPresent();
    }

    @Test
    @DisplayName("List parser profiles: returns only profiles for the current tenant")
    void listParserProfiles_returnsTenantProfiles() {
        UUID serviceId = createService("svc-list-parser-" + testRunId);
        post("/parser-profiles", minimalRequest(serviceId, "list-parser-" + testRunId))
                .expectStatus().isCreated();

        get("/parser-profiles")
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(1)
                .jsonPath("$[0].name").isEqualTo("list-parser-" + testRunId);
    }

    @Test
    @DisplayName("Get parser profile by ID: returns correct profile")
    void getParserProfileById_returnsCorrectProfile() {
        UUID serviceId = createService("svc-get-parser-" + testRunId);
        UUID profileId = post("/parser-profiles", minimalRequest(serviceId, "get-parser-" + testRunId))
                .expectStatus().isCreated()
                .expectBody(ParserProfileResponse.class)
                .returnResult().getResponseBody().getId();

        get("/parser-profiles/" + profileId)
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isEqualTo(profileId.toString())
                .jsonPath("$.name").isEqualTo("get-parser-" + testRunId)
                .jsonPath("$.version").isEqualTo(1);
    }

    @Test
    @DisplayName("Update parser profile: increments version and creates history entry")
    void updateParserProfile_incrementsVersionAndCreatesHistory() {
        UUID serviceId = createService("svc-update-parser-" + testRunId);
        UUID profileId = post("/parser-profiles", CreateParserProfileRequest.builder()
                .serviceId(serviceId)
                .name("update-parser-" + testRunId)
                .format(LogFormat.JSON)
                .description("Original")
                .build())
                .expectStatus().isCreated()
                .expectBody(ParserProfileResponse.class)
                .returnResult().getResponseBody().getId();

        put("/parser-profiles/" + profileId, UpdateParserProfileRequest.builder()
                .description("Updated description")
                .build())
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.version").isEqualTo(2)
                .jsonPath("$.description").isEqualTo("Updated description");

        // history has 2 entries: v1 (initial create) and v2 (from this update)
        get("/parser-profiles/" + profileId + "/history")
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(2);
    }

    @Test
        @DisplayName("Rollback parser profile: restores previous version content and creates new version")
    void rollbackParserProfile_restoresPreviousVersion() {
        UUID serviceId = createService("svc-rollback-parser-" + testRunId);
        UUID profileId = post("/parser-profiles", CreateParserProfileRequest.builder()
                .serviceId(serviceId)
                .name("rollback-parser-" + testRunId)
                .format(LogFormat.JSON)
                .description("Original description")
                .build())
                .expectStatus().isCreated()
                .expectBody(ParserProfileResponse.class)
                .returnResult().getResponseBody().getId();

        put("/parser-profiles/" + profileId, UpdateParserProfileRequest.builder()
                .description("Updated")
                .build())
                .expectStatus().isOk();

        authenticatedHttp()
                .post()
                .uri("/parser-profiles/" + profileId + "/rollback/1")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.version").isEqualTo(3)
                .jsonPath("$.description").isEqualTo("Original description");
    }

    @Test
    @DisplayName("Delete parser profile: removes entity from DB")
    void deleteParserProfile_removesFromDatabase() {
        UUID serviceId = createService("svc-delete-parser-" + testRunId);
        UUID profileId = post("/parser-profiles", minimalRequest(serviceId, "delete-parser-" + testRunId))
                .expectStatus().isCreated()
                .expectBody(ParserProfileResponse.class)
                .returnResult().getResponseBody().getId();

        delete("/parser-profiles/" + profileId).expectStatus().isNoContent();

        assertThat(parserProfileRepository.findById(profileId)).isEmpty();
    }

    @Test
    @DisplayName("Tenant isolation: parser profiles are not visible across tenants")
    void parserProfiles_tenantIsolation() {
        String secondRunId = uniqueId();
        Tenant otherTenant = createTenant("other-pp-tenant-" + secondRunId);
        User otherUser = createUser(
                "other-pp-user-" + secondRunId + "@test.com",
                "Other", "User",
                otherTenant
        );

        UUID myServiceId = createService("svc-pp-isolation-" + testRunId);
        post("/parser-profiles", minimalRequest(myServiceId, "my-parser-" + testRunId))
                .expectStatus().isCreated();

        getAs(otherUser.getEmail(), TEST_PASSWORD, "/parser-profiles")
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(0);
    }

    @Test
        @DisplayName("Duplicate parser profile for same service: returns 409")
    void createParserProfile_duplicateForSameService_returns409() {
        UUID serviceId = createService("svc-dup-parser-" + testRunId);
        post("/parser-profiles", minimalRequest(serviceId, "first-parser-" + testRunId))
                .expectStatus().isCreated();

        post("/parser-profiles", minimalRequest(serviceId, "second-parser-" + testRunId))
                .expectStatus().isEqualTo(409);
    }
}
