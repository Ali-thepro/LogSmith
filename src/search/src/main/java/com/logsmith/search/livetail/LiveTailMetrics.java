package com.logsmith.search.livetail;

import com.logsmith.search.service.LiveTailService;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class LiveTailMetrics {

    public LiveTailMetrics(MeterRegistry meterRegistry, LiveTailService liveTailService) {
        meterRegistry.gauge("livetail.connections.active", liveTailService, LiveTailService::activeSessionCount);
    }
}
