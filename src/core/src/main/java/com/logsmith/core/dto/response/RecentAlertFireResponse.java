package com.logsmith.core.dto.response;

import com.logsmith.core.entity.AlertRuleFire;
import com.logsmith.core.entity.NotificationStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecentAlertFireResponse {

    private UUID id;
    private UUID alertRuleId;
    private String alertRuleName;
    private UUID serviceId;
    private String serviceName;
    private Instant firedAt;
    private Long evaluatedCount;
    private NotificationStatus notificationStatus;

    public static RecentAlertFireResponse fromEntity(AlertRuleFire fire) {
        var rule = fire.getAlertRule();
        var service = rule.getLogService();
        return RecentAlertFireResponse.builder()
                .id(fire.getId())
                .alertRuleId(rule.getId())
                .alertRuleName(rule.getName())
                .serviceId(service != null ? service.getId() : null)
                .serviceName(service != null ? service.getName() : null)
                .firedAt(fire.getFiredAt())
                .evaluatedCount(fire.getEvaluatedCount())
                .notificationStatus(fire.getNotificationStatus())
                .build();
    }
}
