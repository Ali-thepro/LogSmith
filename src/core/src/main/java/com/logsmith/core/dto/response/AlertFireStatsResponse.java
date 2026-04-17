package com.logsmith.core.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AlertFireStatsResponse {
    private long fireCount7d;
    private Instant lastFiredAt;
    private double successRate;
}
