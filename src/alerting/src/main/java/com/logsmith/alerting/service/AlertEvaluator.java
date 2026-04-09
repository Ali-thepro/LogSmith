package com.logsmith.alerting.service;

import com.logsmith.alerting.entity.AlertRule;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class AlertEvaluator {

    public record EvaluationResult(boolean shouldFire, long eventCount) {
    }

    public EvaluationResult evaluate(AlertRule rule, long eventCount) {
        return switch (rule.getType()) {
            case THRESHOLD -> new EvaluationResult(eventCount > rule.getThreshold(), eventCount);
            case SILENCE -> new EvaluationResult(eventCount == 0, eventCount);
        };
    }

    public boolean isInCooldown(AlertRule rule, Instant now) {
        if (rule.getLastFiredAt() == null) {
            return false;
        }
        return rule.getLastFiredAt().plusSeconds(rule.getCooldownSeconds()).isAfter(now);
    }
}
