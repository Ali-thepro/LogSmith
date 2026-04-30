package com.logsmith.alerting.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class AlertingMetrics {

    private final MeterRegistry registry;

    public AlertingMetrics(MeterRegistry registry) {
        this.registry = registry;
    }

    public void recordEvaluation(String rule, String status) {
        Counter.builder("logsmith.alert.evaluations")
                .description("Alert rule evaluations")
                .tag("rule", rule == null ? "unknown" : rule)
                .tag("status", status == null ? "unknown" : status)
                .register(registry)
                .increment();
    }

    public void recordFired(String severity, String tenant) {
        Counter.builder("logsmith.alerts.fired")
                .description("Alert notifications dispatched")
                .tag("severity", severity == null ? "unknown" : severity)
                .tag("tenant", tenant == null ? "unknown" : tenant)
                .register(registry)
                .increment();
    }
}
