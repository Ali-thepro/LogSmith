package com.logsmith.alerting.service;

import com.logsmith.alerting.entity.AlertRule;
import com.logsmith.alerting.entity.AlertRuleFire;
import com.logsmith.alerting.entity.NotificationStatus;
import com.logsmith.alerting.metrics.AlertingMetrics;
import com.logsmith.alerting.repository.AlertRuleFireRepository;
import com.logsmith.alerting.repository.AlertRuleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class AlertRuleEvaluationService {

    private final AlertSearchService searchService;
    private final AlertEvaluator evaluator;
    private final AlertNotificationDispatcher dispatcher;
    private final AlertRuleRepository alertRuleRepository;
    private final AlertRuleFireRepository fireRepository;
    private final AlertingMetrics metrics;

    @Transactional
    public boolean evaluateRule(AlertRule rule) {
        MDC.put("ruleId", rule.getId().toString());
        MDC.put("tenant", rule.getTenant().getAlias());
        try {
            Instant now = Instant.now();

            if (evaluator.isInCooldown(rule, now)) {
                log.debug("Rule '{}' in cooldown, skipping", rule.getName());
                return false;
            }

            long count = searchService.countEventsForWindow(
                    rule.getTenant().getId(),
                    rule.getLogService() != null ? rule.getLogService().getId() : null,
                    rule.getQuery(),
                    Duration.ofSeconds(rule.getWindowSeconds())
            );

            AlertEvaluator.EvaluationResult result = evaluator.evaluate(rule, count);
            if (result.shouldFire()) {
                NotificationStatus status = dispatcher.dispatch(rule, rule.getChannels(), result, now);
                rule.setLastFiredAt(now);
                alertRuleRepository.save(rule);

                AlertRuleFire fire = AlertRuleFire.builder()
                        .alertRule(rule)
                        .tenant(rule.getTenant())
                        .firedAt(now)
                        .evaluatedCount(result.eventCount())
                        .windowSeconds(rule.getWindowSeconds())
                        .notificationStatus(status)
                        .build();
                fireRepository.save(fire);

                metrics.recordEvaluation(rule.getName(), "matched");
                metrics.recordFired(
                        rule.getType() != null ? rule.getType().name() : "unknown",
                        rule.getTenant() != null ? rule.getTenant().getAlias() : "unknown");
                log.info("FIRED: rule='{}', type={}, count={}, status={}", rule.getName(), rule.getType(), count, status);
                return true;
            }

            metrics.recordEvaluation(rule.getName(), "no_match");
            log.info("Rule '{}': count={}, threshold={} (THRESHOLD fires when count > threshold)", rule.getName(), count, rule.getThreshold());
            return false;
        } catch (Exception e) {
            metrics.recordEvaluation(rule.getName(), "error");
            log.warn("Evaluation failed for rule '{}': {}", rule.getName(), e.getMessage());
            return false;
        } finally {
            MDC.clear();
        }
    }
}
