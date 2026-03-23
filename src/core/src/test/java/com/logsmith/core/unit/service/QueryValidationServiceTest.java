package com.logsmith.core.unit.service;

import com.logsmith.core.dto.QueryValidationResponse;
import com.logsmith.core.service.QueryValidationService;
import com.logsmith.core.unit.base.BaseUnitTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.opensearch.client.opensearch.OpenSearchClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@DisplayName("QueryValidationService Tests")
class QueryValidationServiceTest extends BaseUnitTest {

    @Mock
    private OpenSearchClient openSearchClient;

    private QueryValidationService queryValidationService;

    @BeforeEach
    void setUp() {
        queryValidationService = new QueryValidationService(openSearchClient);
    }

    @Test
    @DisplayName("should return valid=true when OpenSearch validation is unavailable")
    void validate_OpenSearchUnavailable_ReturnsValidTrue() {
        // Given
        when(openSearchClient.indices()).thenThrow(new RuntimeException("OpenSearch down"));

        // When
        QueryValidationResponse response = queryValidationService.validate("level:ERROR");

        // Then
        assertThat(response.valid()).isTrue();
        assertThat(response.error()).isNull();
    }
}

