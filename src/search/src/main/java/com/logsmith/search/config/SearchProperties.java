package com.logsmith.search.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "logsmith.search")
public record SearchProperties(
        int defaultPageSize,
        int maxPageSize,
        int defaultTimeRangeMinutes,
        int queryTimeoutSeconds
) {
    public SearchProperties {
        if (defaultPageSize <= 0) defaultPageSize = 100;
        if (maxPageSize <= 0) maxPageSize = 500;
        if (defaultTimeRangeMinutes <= 0) defaultTimeRangeMinutes = 15;
        if (queryTimeoutSeconds <= 0) queryTimeoutSeconds = 30;
    }
}
