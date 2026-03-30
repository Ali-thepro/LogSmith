package com.logsmith.alerting.integration;

import com.logsmith.alerting.entity.AlertRule;
import com.logsmith.alerting.entity.AlertRuleFire;
import com.logsmith.alerting.entity.AlertStatus;
import com.logsmith.alerting.entity.NotificationStatus;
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
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest
@Testcontainers
@ActiveProfiles("integration")
class ThresholdAlertIntegrationTest {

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

    private UUID tenantId;
    private UUID serviceId;

    @BeforeEach
    void setUp() {
        fireRepository.deleteAll();
        alertRuleRepository.deleteAll();
        jdbcTemplate.execute("DELETE FROM services");
        jdbcTemplate.execute("DELETE FROM tenants");

        tenantId = UUID.randomUUID();
        serviceId = UUID.randomUUID();

        jdbcTemplate.update(
                "INSERT INTO tenants (id, alias) VALUES (?, ?)",
                tenantId, "test-tenant");

        jdbcTemplate.update(
                "INSERT INTO services (id, tenant_id, name) VALUES (?, ?, ?)",
                serviceId, tenantId, "test-service");
    }

    private AlertRule createThresholdRule(long threshold) {
        UUID ruleId = UUID.randomUUID();
        jdbcTemplate.update(
                "INSERT INTO alert_rules (id, tenant_id, service_id, name, type, status, query, threshold, window_seconds, cooldown_seconds, created_by) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                ruleId, tenantId, serviceId,
                "Threshold Test", "THRESHOLD", "ENABLED",
                "status:[500 TO 599]", threshold,
                5, 60,
                "integration-test");

        return alertRuleRepository.findByStatusWithRelations(AlertStatus.ENABLED).stream()
                .filter(r -> Objects.equals(r.getId(), ruleId))
                .findFirst()
                .orElseThrow();
    }

    @Test
    @DisplayName("THRESHOLD alert should fire when count is greater than threshold")
    void thresholdAlert_fires_whenCountGreaterThanThreshold() {
        AlertRule thresholdRule = createThresholdRule(2);
        when(alertSearchService.countEventsForWindow(any(), any(), any(), any(Duration.class)))
                .thenReturn(3L);

        boolean fired = evaluationService.evaluateRule(thresholdRule);

        assertThat(fired).isTrue();
        List<AlertRuleFire> fires = fireRepository.findAll();
        assertThat(fires).hasSize(1);
        assertThat(fires.get(0).getEvaluatedCount()).isEqualTo(3L);
        assertThat(fires.get(0).getNotificationStatus()).isEqualTo(NotificationStatus.SUCCESS);
    }

    @Test
    @DisplayName("THRESHOLD alert should NOT fire when count equals threshold")
    void thresholdAlert_doesNotFire_whenCountEqualsThreshold() {
        AlertRule thresholdRule = createThresholdRule(2);
        when(alertSearchService.countEventsForWindow(any(), any(), any(), any(Duration.class)))
                .thenReturn(2L);

        boolean fired = evaluationService.evaluateRule(thresholdRule);

        assertThat(fired).isFalse();
        assertThat(fireRepository.findAll()).isEmpty();
    }
}
