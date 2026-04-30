package com.logsmith.retrieval.metrics;

import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicInteger;

@Component
public class RetrievalMetrics {

    private final AtomicInteger activeJobs = new AtomicInteger(0);

    public RetrievalMetrics(MeterRegistry registry) {
        registry.gauge("logsmith.retrieval.jobs.active", activeJobs);
    }

    public void jobStarted() {
        activeJobs.incrementAndGet();
    }

    public void jobFinished() {
        activeJobs.decrementAndGet();
    }
}
