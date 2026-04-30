package com.logsmith.search.metrics;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
public class SearchMetrics {

    private final MeterRegistry registry;

    public SearchMetrics(MeterRegistry registry) {
        this.registry = registry;
    }

    public void recordQuery(String type, long nanos) {
        Timer.builder("logsmith.search.query.duration")
                .description("OpenSearch query execution time")
                .tag("type", type == null ? "unknown" : type)
                .register(registry)
                .record(nanos, TimeUnit.NANOSECONDS);
    }
}
