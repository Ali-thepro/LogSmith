package com.logsmith.alerting.service;

import com.logsmith.alerting.entity.AlertRule;
import com.logsmith.alerting.entity.AlertRuleFire;
import com.logsmith.alerting.entity.AlertType;
import com.logsmith.alerting.entity.LogService;
import com.logsmith.alerting.entity.NotificationStatus;
import com.logsmith.alerting.entity.Tenant;
import com.logsmith.alerting.metrics.AlertingMetrics;
import com.logsmith.alerting.repository.AlertRuleFireRepository;
import com.logsmith.alerting.repository.AlertRuleRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AlertRuleEvaluationServiceTest {

    @Test
    void evaluateRuleReturnsTrueAndPersistsOnFire() {
        AlertSearchService searchService = mock(AlertSearchService.class);
        AlertEvaluator evaluator = new AlertEvaluator();
        AlertNotificationDispatcher dispatcher = mock(AlertNotificationDispatcher.class);
        AlertRuleRepository ruleRepository = mock(AlertRuleRepository.class);
        AlertRuleFireRepository fireRepository = mock(AlertRuleFireRepository.class);

        AlertingMetrics alertingMetrics = new AlertingMetrics(new SimpleMeterRegistry());
        AlertRuleEvaluationService service = new AlertRuleEvaluationService(
                searchService, evaluator, dispatcher, ruleRepository, fireRepository, alertingMetrics
        );

        AlertRule rule = thresholdRule();
        when(searchService.countEventsForWindow(any(), any(), any(), any())).thenReturn(150L);
        when(dispatcher.dispatch(any(), any(), any(), any())).thenReturn(NotificationStatus.SUCCESS);

        boolean didFire = service.evaluateRule(rule);

        assertThat(didFire).isTrue();
        assertThat(rule.getLastFiredAt()).isNotNull();
        verify(ruleRepository).save(rule);
        verify(fireRepository).save(any(AlertRuleFire.class));
    }

    @Test
    void evaluateRuleReturnsFalseWhenNoFire() {
        AlertSearchService searchService = mock(AlertSearchService.class);
        AlertEvaluator evaluator = new AlertEvaluator();
        AlertNotificationDispatcher dispatcher = mock(AlertNotificationDispatcher.class);
        AlertRuleRepository ruleRepository = mock(AlertRuleRepository.class);
        AlertRuleFireRepository fireRepository = mock(AlertRuleFireRepository.class);

        AlertingMetrics alertingMetrics = new AlertingMetrics(new SimpleMeterRegistry());
        AlertRuleEvaluationService service = new AlertRuleEvaluationService(
                searchService, evaluator, dispatcher, ruleRepository, fireRepository, alertingMetrics
        );

        AlertRule rule = thresholdRule();
        when(searchService.countEventsForWindow(any(), any(), any(), any())).thenReturn(20L);

        boolean didFire = service.evaluateRule(rule);

        assertThat(didFire).isFalse();
    }

    @Test
    void evaluateRuleSkipsWhenInCooldown() {
        AlertSearchService searchService = mock(AlertSearchService.class);
        AlertEvaluator evaluator = new AlertEvaluator();
        AlertNotificationDispatcher dispatcher = mock(AlertNotificationDispatcher.class);
        AlertRuleRepository ruleRepository = mock(AlertRuleRepository.class);
        AlertRuleFireRepository fireRepository = mock(AlertRuleFireRepository.class);

        AlertingMetrics alertingMetrics = new AlertingMetrics(new SimpleMeterRegistry());
        AlertRuleEvaluationService service = new AlertRuleEvaluationService(
                searchService, evaluator, dispatcher, ruleRepository, fireRepository, alertingMetrics
        );

        AlertRule rule = thresholdRule();
        rule.setLastFiredAt(Instant.now().minusSeconds(30));
        rule.setCooldownSeconds(300);

        boolean didFire = service.evaluateRule(rule);

        assertThat(didFire).isFalse();
        verify(searchService, never()).countEventsForWindow(any(), any(), any(), any());
        verify(dispatcher, never()).dispatch(any(), any(), any(), any());
    }

    @Test
    void evaluateRuleFiresForSilenceTypeWhenCountZero() {
        AlertSearchService searchService = mock(AlertSearchService.class);
        AlertEvaluator evaluator = new AlertEvaluator();
        AlertNotificationDispatcher dispatcher = mock(AlertNotificationDispatcher.class);
        AlertRuleRepository ruleRepository = mock(AlertRuleRepository.class);
        AlertRuleFireRepository fireRepository = mock(AlertRuleFireRepository.class);

        AlertingMetrics alertingMetrics = new AlertingMetrics(new SimpleMeterRegistry());
        AlertRuleEvaluationService service = new AlertRuleEvaluationService(
                searchService, evaluator, dispatcher, ruleRepository, fireRepository, alertingMetrics
        );

        AlertRule rule = silenceRule();
        when(searchService.countEventsForWindow(any(), any(), any(), any())).thenReturn(0L);
        when(dispatcher.dispatch(any(), any(), any(), any())).thenReturn(NotificationStatus.SUCCESS);

        boolean didFire = service.evaluateRule(rule);

        assertThat(didFire).isTrue();
        verify(ruleRepository).save(rule);
        verify(fireRepository).save(any(AlertRuleFire.class));
    }

    @Test
    void evaluateRuleReturnsFalseWhenSearchFails() {
        AlertSearchService searchService = mock(AlertSearchService.class);
        AlertEvaluator evaluator = new AlertEvaluator();
        AlertNotificationDispatcher dispatcher = mock(AlertNotificationDispatcher.class);
        AlertRuleRepository ruleRepository = mock(AlertRuleRepository.class);
        AlertRuleFireRepository fireRepository = mock(AlertRuleFireRepository.class);

        AlertingMetrics alertingMetrics = new AlertingMetrics(new SimpleMeterRegistry());
        AlertRuleEvaluationService service = new AlertRuleEvaluationService(
                searchService, evaluator, dispatcher, ruleRepository, fireRepository, alertingMetrics
        );

        AlertRule rule = thresholdRule();
        when(searchService.countEventsForWindow(any(), any(), any(), any())).thenThrow(new RuntimeException("boom"));

        boolean didFire = service.evaluateRule(rule);

        assertThat(didFire).isFalse();
        verify(dispatcher, never()).dispatch(any(), any(), any(), any());
        verify(ruleRepository, never()).save(any());
        verify(fireRepository, never()).save(any());
    }

    private AlertRule thresholdRule() {
        Tenant tenant = new Tenant();
        tenant.setId(UUID.randomUUID());
        tenant.setAlias("acme");

        AlertRule rule = new AlertRule();
        rule.setId(UUID.randomUUID());
        rule.setTenant(tenant);
        rule.setName("rule-1");
        rule.setType(AlertType.THRESHOLD);
        rule.setQuery("level:ERROR");
        rule.setThreshold(100L);
        rule.setWindowSeconds(300);
        rule.setCooldownSeconds(900);
        rule.setChannels(new ArrayList<>());
        return rule;
    }

    private AlertRule silenceRule() {
        AlertRule rule = thresholdRule();
        rule.setType(AlertType.SILENCE);
        rule.setThreshold(null);
        rule.setLogService(new LogService());
        return rule;
    }
}
