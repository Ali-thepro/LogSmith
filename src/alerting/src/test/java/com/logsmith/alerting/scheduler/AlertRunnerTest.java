package com.logsmith.alerting.scheduler;

import com.logsmith.alerting.entity.AlertRule;
import com.logsmith.alerting.entity.AlertStatus;
import com.logsmith.alerting.repository.AlertRuleRepository;
import com.logsmith.alerting.service.AlertRuleEvaluationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AlertRunnerTest {

    private AlertRuleRepository alertRuleRepository;
    private AlertRuleEvaluationService evaluationService;
    private AlertRunner runner;

    @BeforeEach
    void setUp() {
        alertRuleRepository = mock(AlertRuleRepository.class);
        evaluationService = mock(AlertRuleEvaluationService.class);
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(2);
        executor.initialize();
        runner = new AlertRunner(alertRuleRepository, evaluationService, executor);
    }

    @Test
    void runCycleSkipsWhenNoRules() {
        when(alertRuleRepository.findByStatusWithRelations(AlertStatus.ENABLED)).thenReturn(List.of());

        runner.runCycle();

        verify(evaluationService, times(0)).evaluateRule(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void runCycleEvaluatesAllEnabledRules() {
        AlertRule rule1 = new AlertRule();
        rule1.setId(UUID.randomUUID());
        AlertRule rule2 = new AlertRule();
        rule2.setId(UUID.randomUUID());
        when(alertRuleRepository.findByStatusWithRelations(AlertStatus.ENABLED)).thenReturn(List.of(rule1, rule2));
        when(evaluationService.evaluateRule(rule1)).thenReturn(true);
        when(evaluationService.evaluateRule(rule2)).thenReturn(false);

        runner.runCycle();

        verify(evaluationService).evaluateRule(rule1);
        verify(evaluationService).evaluateRule(rule2);
    }

    @Test
    void runCycleContinuesWhenOneRuleEvaluationThrows() {
        AlertRule rule1 = new AlertRule();
        rule1.setId(UUID.randomUUID());
        AlertRule rule2 = new AlertRule();
        rule2.setId(UUID.randomUUID());
        when(alertRuleRepository.findByStatusWithRelations(AlertStatus.ENABLED)).thenReturn(List.of(rule1, rule2));
        doThrow(new RuntimeException("failed rule")).when(evaluationService).evaluateRule(rule1);
        when(evaluationService.evaluateRule(rule2)).thenReturn(true);

        runner.runCycle();

        verify(evaluationService).evaluateRule(rule1);
        verify(evaluationService).evaluateRule(rule2);
    }
}
