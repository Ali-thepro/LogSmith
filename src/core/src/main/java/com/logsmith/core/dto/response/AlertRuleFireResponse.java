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
public class AlertRuleFireResponse {

    private UUID id;
    private UUID alertRuleId;
    private Instant firedAt;
    private Long evaluatedCount;
    private Integer windowSeconds;
    private NotificationStatus notificationStatus;
    private String errorMessage;
    private Instant createdAt;

    public static AlertRuleFireResponse fromEntity(AlertRuleFire fire) {
        return AlertRuleFireResponse.builder()
                .id(fire.getId())
                .alertRuleId(fire.getAlertRule().getId())
                .firedAt(fire.getFiredAt())
                .evaluatedCount(fire.getEvaluatedCount())
                .windowSeconds(fire.getWindowSeconds())
                .notificationStatus(fire.getNotificationStatus())
                .errorMessage(fire.getErrorMessage())
                .createdAt(fire.getCreatedAt())
                .build();
    }
}
