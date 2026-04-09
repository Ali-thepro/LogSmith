package com.logsmith.alerting.integration;

import com.logsmith.alerting.entity.*;
import com.logsmith.alerting.repository.AlertRuleFireRepository;
import com.logsmith.alerting.repository.AlertRuleRepository;
import com.logsmith.alerting.service.AlertRuleEvaluationService;
import com.logsmith.alerting.service.AlertSearchService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Integration test for the SILENCE alert type.
 * Uses PostgreSQL (Testcontainers) for persistence. The search service is mocked
 * to return 0 events, which triggers a SILENCE alert. Tests the full evaluation
 * pipeline: cooldown check -> search -> evaluate -> persist fire record.
 */
@SpringBootTest
@Testcontainers
@ActiveProfiles("integration")
class SilenceAlertIntegrationTest {

    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.1-alpine")
            .withDatabaseName("logsmith_test")
            .withUsername("logsmith")
            .withPassword("logsmith")
            .withInitScript("schema.sql");

    @MockitoBean
    private JavaMailSender javaMailSender;

    @MockitoBean
    private AlertSearchService alertSearchService;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private AlertRuleEvaluationService evaluationService;

    @Autowired
    private AlertRuleRepository alertRuleRepository;

    @Autowired
    private AlertRuleFireRepository fireRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private AlertRule silenceRule;

    @BeforeEach
    void setUp() {
        fireRepository.deleteAll();
        alertRuleRepository.deleteAll();
        jdbcTemplate.execute("DELETE FROM services");
        jdbcTemplate.execute("DELETE FROM tenants");

        when(alertSearchService.countEventsForWindow(any(), any(), any(), any(Duration.class)))
                .thenReturn(0L);

        UUID tenantId = UUID.randomUUID();
        UUID serviceId = UUID.randomUUID();
        UUID ruleId = UUID.randomUUID();

        jdbcTemplate.update(
                "INSERT INTO tenants (id, alias) VALUES (?, ?)",
                tenantId, "test-tenant");

        jdbcTemplate.update(
                "INSERT INTO services (id, tenant_id, name) VALUES (?, ?, ?)",
                serviceId, tenantId, "test-service");

        jdbcTemplate.update(
                "INSERT INTO alert_rules (id, tenant_id, service_id, name, type, status, query, threshold, window_seconds, cooldown_seconds, created_by) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                ruleId, tenantId, serviceId,
                "Silence Test", "SILENCE", "ENABLED",
                null, null,
                5, 60,
                "integration-test");

        silenceRule = alertRuleRepository.findByStatusWithRelations(AlertStatus.ENABLED).get(0);
    }

    @Test
    @DisplayName("SILENCE alert should fire when no events found in window")
    void silenceAlert_fires_whenNoEventsInWindow() {
        boolean fired = evaluationService.evaluateRule(silenceRule);

        assertThat(fired).isTrue();

        List<AlertRuleFire> fires = fireRepository.findAll();
        assertThat(fires).hasSize(1);

        AlertRuleFire fire = fires.get(0);
        assertThat(fire.getEvaluatedCount()).isEqualTo(0L);
        assertThat(fire.getWindowSeconds()).isEqualTo(5);
        assertThat(fire.getNotificationStatus()).isEqualTo(NotificationStatus.SUCCESS);
        assertThat(fire.getFiredAt()).isNotNull();

        AlertRule updated = alertRuleRepository.findById(silenceRule.getId()).orElseThrow();
        assertThat(updated.getLastFiredAt()).isNotNull();
    }

    @Test
    @DisplayName("SILENCE alert should NOT fire during cooldown period")
    void silenceAlert_doesNotFire_duringCooldown() {
        silenceRule.setLastFiredAt(Instant.now());
        alertRuleRepository.save(silenceRule);

        boolean fired = evaluationService.evaluateRule(silenceRule);

        assertThat(fired).isFalse();
        assertThat(fireRepository.findAll()).isEmpty();
    }

    @Test
    @DisplayName("SILENCE alert should fire again after cooldown expires")
    void silenceAlert_firesAgain_afterCooldownExpires() {
        silenceRule.setLastFiredAt(Instant.now().minusSeconds(120));
        alertRuleRepository.save(silenceRule);

        boolean fired = evaluationService.evaluateRule(silenceRule);

        assertThat(fired).isTrue();
        assertThat(fireRepository.findAll()).hasSize(1);
    }

    @Test
    @DisplayName("SILENCE alert should NOT fire when events exist in window")
    void silenceAlert_doesNotFire_whenEventsExist() {
        when(alertSearchService.countEventsForWindow(any(), any(), any(), any(Duration.class)))
                .thenReturn(5L);

        boolean fired = evaluationService.evaluateRule(silenceRule);

        assertThat(fired).isFalse();
        assertThat(fireRepository.findAll()).isEmpty();
    }

}
