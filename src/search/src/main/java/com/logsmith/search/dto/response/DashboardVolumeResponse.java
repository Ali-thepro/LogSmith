package com.logsmith.search.dto.response;

import java.time.Instant;
import java.util.List;

public record DashboardVolumeResponse(List<ServiceSeries> services) {

    public record ServiceSeries(String serviceId, List<VolumeBucket> buckets) {}

    public record VolumeBucket(Instant timestamp, long count) {}
}
