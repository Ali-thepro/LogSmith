package com.logsmith.search.dto.response;

import java.time.Instant;
import java.util.List;

public record ServicesSummaryResponse(List<ServiceSummary> services) {

    public record ServiceSummary(
            String serviceId,
            long totalLogs24h,
            Instant lastLogTimestamp
    ) {}
}
