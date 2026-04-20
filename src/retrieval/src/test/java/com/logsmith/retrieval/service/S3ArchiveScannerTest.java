package com.logsmith.retrieval.service;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class S3ArchiveScannerTest {

    @Test
    void shouldExtractPartitionHourFromKey() {
        Instant hour = S3ArchiveScanner.extractPartitionHour(
                "topics/logs.normalised.tenant.service/year=2026/month=04/day=13/hour=15/file.json"
        );
        assertThat(hour).isEqualTo(Instant.parse("2026-04-13T15:00:00Z"));
    }

    @Test
    void shouldReturnNullForMalformedKey() {
        Instant hour = S3ArchiveScanner.extractPartitionHour("topics/logs.normalised.tenant.service/file.json");
        assertThat(hour).isNull();
    }

    @Test
    void shouldValidateTenantScopePrefix() {
        assertThat(S3ArchiveScanner.isTenantScopedKey("topics/logs.normalised.t1.s1/year=2026/month=01/day=01/hour=01/a", "t1"))
                .isTrue();
        assertThat(S3ArchiveScanner.isTenantScopedKey("topics/logs.normalised.t2.s1/year=2026/month=01/day=01/hour=01/a", "t1"))
                .isFalse();
    }

    @Test
    void shouldExtractServiceIdFromTenantScopedKey() {
        String serviceId = S3ArchiveScanner.extractServiceId(
                "topics/logs.normalised.t1.s1/year=2026/month=01/day=01/hour=01/a",
                "t1"
        );
        assertThat(serviceId).isEqualTo("s1");
    }

    @Test
    void shouldReturnNullServiceIdForMalformedOrCrossTenantKey() {
        assertThat(S3ArchiveScanner.extractServiceId("topics/logs.normalised.t1.s1", "t1")).isNull();
        assertThat(S3ArchiveScanner.extractServiceId(
                "topics/logs.normalised.t2.s1/year=2026/month=01/day=01/hour=01/a",
                "t1"
        )).isNull();
    }
}
