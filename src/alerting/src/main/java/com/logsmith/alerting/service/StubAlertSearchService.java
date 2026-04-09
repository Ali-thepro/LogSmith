package com.logsmith.alerting.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Random;
import java.util.UUID;

@Slf4j
@Service
@ConditionalOnProperty(name = "alert.engine.search.stub", havingValue = "true", matchIfMissing = true)
public class StubAlertSearchService implements AlertSearchService {
    private final Random random = new Random();

    @Override
    public long countEventsForWindow(UUID tenantId, UUID serviceId, String query, Duration window) {
        long count = random.nextLong(200);
        log.debug("STUB: tenant={}, query='{}', window={}s -> count={}", tenantId, query, window.getSeconds(), count);
        return count;
    }
}
