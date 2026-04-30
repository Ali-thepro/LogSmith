package com.logsmith.ingest.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class IngestMetrics {

    private final Counter bytesCounter;
    private final Counter logsCounter;

    public IngestMetrics(MeterRegistry registry) {
        this.bytesCounter = Counter.builder("logsmith.ingest.bytes")
                .description("Bytes accepted by ingest")
                .baseUnit("bytes")
                .register(registry);
        this.logsCounter = Counter.builder("logsmith.logs.ingested")
                .description("Log events accepted by ingest")
                .register(registry);
    }

    public void recordIngested(long bytes, long events) {
        bytesCounter.increment(bytes);
        logsCounter.increment(events);
    }
}
