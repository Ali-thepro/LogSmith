package com.logsmith.alerting.dto;

import com.logsmith.alerting.entity.AlertType;

import java.time.Instant;
import java.util.UUID;

public record AlertNotificationPayload(
        UUID alertRuleId,
        String alertRuleName,
        AlertType type,
        String tenantAlias,
        String serviceName,
        String query,
        Long threshold,
        long evaluatedCount,
        int windowSeconds,
        Instant firedAt,
        boolean isTest
) {
}
