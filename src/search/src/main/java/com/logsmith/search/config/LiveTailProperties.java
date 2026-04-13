package com.logsmith.search.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "logsmith.search.live-tail")
public record LiveTailProperties(
        int maxPerTenant,
        int maxPerUserService,
        int targetRatePerSec,
        int bufferSize,
        int heartbeatIntervalSec,
        int idleTimeoutMin,
        int tokenExpiryGraceSec
) {
    public LiveTailProperties {
        if (maxPerTenant <= 0) maxPerTenant = 10;
        if (maxPerUserService <= 0) maxPerUserService = 3;
        if (targetRatePerSec <= 0) targetRatePerSec = 200;
        if (bufferSize <= 0) bufferSize = 1000;
        if (heartbeatIntervalSec <= 0) heartbeatIntervalSec = 30;
        if (idleTimeoutMin <= 0) idleTimeoutMin = 15;
        if (tokenExpiryGraceSec <= 0) tokenExpiryGraceSec = 30;
    }
}
