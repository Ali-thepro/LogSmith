package com.logsmith.alerting.service;

import java.time.Duration;
import java.util.UUID;

public interface AlertSearchService {
    long countEventsForWindow(UUID tenantId, UUID serviceId, String query, Duration window);
}
