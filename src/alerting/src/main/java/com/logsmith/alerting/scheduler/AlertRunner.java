package com.logsmith.alerting.scheduler;

import com.logsmith.alerting.entity.AlertRule;
import com.logsmith.alerting.entity.AlertStatus;
import com.logsmith.alerting.repository.AlertRuleRepository;
import com.logsmith.alerting.service.AlertRuleEvaluationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "alert.engine.enabled", havingValue = "true")
public class AlertRunner {

    private final AlertRuleRepository alertRuleRepository;
    private final AlertRuleEvaluationService evaluationService;
    private final ThreadPoolTaskExecutor alertEvaluationExecutor;

    @Scheduled(fixedDelayString = "${alert.engine.interval-ms:60000}")
    public void runCycle() {
        long start = System.currentTimeMillis();
        List<AlertRule> rules = alertRuleRepository.findByStatusWithRelations(AlertStatus.ENABLED);

        if (rules.isEmpty()) {
            log.debug("No enabled rules, skipping cycle");
            return;
        }

        log.info("Starting alert cycle: {} enabled rules", rules.size());
        AtomicInteger evaluated = new AtomicInteger(0);
        AtomicInteger fired = new AtomicInteger(0);
        AtomicInteger failed = new AtomicInteger(0);

        List<? extends Future<?>> futures = rules.stream()
                .map(rule -> alertEvaluationExecutor.submit(() -> {
                    try {
                        boolean didFire = evaluationService.evaluateRule(rule);
                        evaluated.incrementAndGet();
                        if (didFire) {
                            fired.incrementAndGet();
                        }
                    } catch (Exception e) {
                        failed.incrementAndGet();
                        log.warn("Rule {} failed: {}", rule.getId(), e.getMessage());
                    }
                }))
                .toList();

        for (Future<?> future : futures) {
            try {
                future.get(30, TimeUnit.SECONDS);
            } catch (TimeoutException e) {
                log.warn("Rule evaluation timed out");
            } catch (Exception e) {
                log.warn("Rule evaluation error: {}", e.getMessage());
            }
        }

        log.info(
                "Alert cycle completed in {}ms: evaluated={}, fired={}, failed={}",
                System.currentTimeMillis() - start,
                evaluated.get(),
                fired.get(),
                failed.get()
        );
    }
}
