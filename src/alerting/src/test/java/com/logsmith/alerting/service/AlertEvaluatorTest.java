package com.logsmith.alerting.service;

import com.logsmith.alerting.entity.AlertRule;
import com.logsmith.alerting.entity.AlertType;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class AlertEvaluatorTest {

    private final AlertEvaluator evaluator = new AlertEvaluator();

    @Test
    void evaluateThresholdReturnsTrueWhenCountAboveThreshold() {
        AlertRule rule = new AlertRule();
        rule.setType(AlertType.THRESHOLD);
        rule.setThreshold(100L);

        AlertEvaluator.EvaluationResult result = evaluator.evaluate(rule, 101L);

        assertThat(result.shouldFire()).isTrue();
        assertThat(result.eventCount()).isEqualTo(101L);
    }

    @Test
    void evaluateThresholdReturnsFalseWhenCountEqualsThreshold() {
        AlertRule rule = new AlertRule();
        rule.setType(AlertType.THRESHOLD);
        rule.setThreshold(100L);

        AlertEvaluator.EvaluationResult result = evaluator.evaluate(rule, 100L);

        assertThat(result.shouldFire()).isFalse();
    }

    @Test
    void evaluateThresholdReturnsFalseWhenCountBelowThreshold() {
        AlertRule rule = new AlertRule();
        rule.setType(AlertType.THRESHOLD);
        rule.setThreshold(100L);

        AlertEvaluator.EvaluationResult result = evaluator.evaluate(rule, 99L);

        assertThat(result.shouldFire()).isFalse();
    }

    @Test
    void evaluateSilenceReturnsTrueWhenCountIsZero() {
        AlertRule rule = new AlertRule();
        rule.setType(AlertType.SILENCE);

        AlertEvaluator.EvaluationResult result = evaluator.evaluate(rule, 0L);

        assertThat(result.shouldFire()).isTrue();
    }

    @Test
    void evaluateSilenceReturnsFalseWhenCountIsNonZero() {
        AlertRule rule = new AlertRule();
        rule.setType(AlertType.SILENCE);

        AlertEvaluator.EvaluationResult result = evaluator.evaluate(rule, 1L);

        assertThat(result.shouldFire()).isFalse();
    }

    @Test
    void isInCooldownReturnsTrueWhenWithinWindow() {
        AlertRule rule = new AlertRule();
        rule.setLastFiredAt(Instant.now().minusSeconds(60));
        rule.setCooldownSeconds(300);

        assertThat(evaluator.isInCooldown(rule, Instant.now())).isTrue();
    }

    @Test
    void isInCooldownReturnsFalseWhenNeverFired() {
        AlertRule rule = new AlertRule();
        rule.setCooldownSeconds(300);

        assertThat(evaluator.isInCooldown(rule, Instant.now())).isFalse();
    }

    @Test
    void isInCooldownReturnsFalseWhenCooldownExpired() {
        AlertRule rule = new AlertRule();
        rule.setLastFiredAt(Instant.now().minusSeconds(400));
        rule.setCooldownSeconds(300);

        assertThat(evaluator.isInCooldown(rule, Instant.now())).isFalse();
    }
}
