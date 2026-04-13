package com.logsmith.search.livetail;

import com.logsmith.search.service.LiveTailService;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

/**
 * Minimum committed observability for live tail (see decision D37).
 * Exposes a single active-sessions gauge; all counters/timers are deferred
 * to the system-wide observability initiative.
 */
@Component
public class LiveTailMetrics {

    public LiveTailMetrics(MeterRegistry meterRegistry, LiveTailService liveTailService) {
        meterRegistry.gauge("livetail.connections.active", liveTailService, LiveTailService::activeSessionCount);
    }
}
