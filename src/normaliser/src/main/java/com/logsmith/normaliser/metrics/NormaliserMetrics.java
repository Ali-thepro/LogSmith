package com.logsmith.normaliser.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
public class NormaliserMetrics {

    private final MeterRegistry registry;
    private final Counter processedCounter;

    public NormaliserMetrics(MeterRegistry registry) {
        this.registry = registry;
        this.processedCounter = Counter.builder("logsmith.normaliser.processed")
                .description("Messages successfully produced to normalised topic")
                .register(registry);
    }

    public void recordProcessed() {
        processedCounter.increment();
    }

    public void recordParse(String profileId, boolean success, long nanos) {
        Timer.builder("logsmith.parse.duration")
                .description("Time spent parsing a log line")
                .tag("profile", profileId == null ? "unknown" : profileId)
                .tag("status", success ? "success" : "failure")
                .publishPercentileHistogram(true)
                .register(registry)
                .record(nanos, TimeUnit.NANOSECONDS);
    }

    public void recordError(String reason) {
        Counter.builder("logsmith.normaliser.errors")
                .description("Normaliser processing errors")
                .tag("reason", reason == null ? "unknown" : reason)
                .register(registry)
                .increment();
    }
}
