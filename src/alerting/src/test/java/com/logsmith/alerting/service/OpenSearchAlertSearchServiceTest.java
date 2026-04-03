package com.logsmith.alerting.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class OpenSearchAlertSearchServiceTest {

    private static final UUID TENANT = UUID.fromString("af897b0f-c70d-465c-9b3b-41662353853e");
    private static final UUID SERVICE = UUID.fromString("acea2e71-7708-446a-9cbb-ce12414c4382");

    @Test
    @DisplayName("indexName with specific service uses double-dash separator")
    void indexName_withService() {
        String result = OpenSearchAlertSearchService.indexName(TENANT, SERVICE);
        assertThat(result).isEqualTo("logs-af897b0f-c70d-465c-9b3b-41662353853e--acea2e71-7708-446a-9cbb-ce12414c4382");
    }

    @Test
    @DisplayName("indexName with null service uses wildcard")
    void indexName_nullService() {
        String result = OpenSearchAlertSearchService.indexName(TENANT, null);
        assertThat(result).isEqualTo("logs-af897b0f-c70d-465c-9b3b-41662353853e--*");
    }

    @Test
    @DisplayName("queryUsesExplicitField detects status range query")
    void queryUsesExplicitField_statusRange() {
        assertThat(OpenSearchAlertSearchService.queryUsesExplicitField("status:[500 TO 599]")).isTrue();
    }

    @Test
    @DisplayName("queryUsesExplicitField false for plain text (use default message field)")
    void queryUsesExplicitField_plainText() {
        assertThat(OpenSearchAlertSearchService.queryUsesExplicitField("error timeout")).isFalse();
    }

    @Test
    @DisplayName("queryUsesExplicitField ignores http scheme")
    void queryUsesExplicitField_httpUrl() {
        assertThat(OpenSearchAlertSearchService.queryUsesExplicitField("https://example.com/path")).isFalse();
    }

    @Test
    @DisplayName("parseNumericFieldRange parses status range for native OpenSearch range query")
    void parseNumericFieldRange_statusRange() {
        Optional<OpenSearchAlertSearchService.NumericFieldRange> r =
                OpenSearchAlertSearchService.parseNumericFieldRange("status:[400 TO 499]");
        assertThat(r).isPresent();
        assertThat(r.get().field()).isEqualTo("status");
        assertThat(r.get().min()).isEqualTo(400L);
        assertThat(r.get().max()).isEqualTo(499L);
    }

    @Test
    @DisplayName("parseNumericFieldRange is case-insensitive on TO")
    void parseNumericFieldRange_toCase() {
        Optional<OpenSearchAlertSearchService.NumericFieldRange> r =
                OpenSearchAlertSearchService.parseNumericFieldRange("status:[500 to 599]");
        assertThat(r).isPresent();
        assertThat(r.get().min()).isEqualTo(500L);
        assertThat(r.get().max()).isEqualTo(599L);
    }

    @Test
    @DisplayName("parseNumericFieldRange empty for compound query_string")
    void parseNumericFieldRange_compoundNotParsed() {
        assertThat(OpenSearchAlertSearchService.parseNumericFieldRange("status:[400 TO 499] AND method:GET"))
                .isEmpty();
    }
}
