package com.logsmith.core.dto.response;

import com.logsmith.core.entity.AlertRule;
import com.logsmith.core.entity.AlertStatus;
import com.logsmith.core.entity.AlertType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AlertRuleResponse {

    private UUID id;
    private String name;
    private String description;
    private AlertType type;
    private AlertStatus status;
    private UUID serviceId;
    private String serviceName;
    private String query;
    private Long threshold;
    private Integer windowSeconds;
    private Integer cooldownSeconds;
    private Instant lastFiredAt;
    private String createdBy;
    private String createdByEmail;
    private List<ChannelResponse> channels;
    private Instant createdAt;
    private Instant updatedAt;

    public static AlertRuleResponse fromEntity(AlertRule rule, String createdByEmail) {
        return AlertRuleResponse.builder()
                .id(rule.getId())
                .name(rule.getName())
                .description(rule.getDescription())
                .type(rule.getType())
                .status(rule.getStatus())
                .query(rule.getQuery())
                .threshold(rule.getThreshold())
                .windowSeconds(rule.getWindowSeconds())
                .cooldownSeconds(rule.getCooldownSeconds())
                .lastFiredAt(rule.getLastFiredAt())
                .serviceId(rule.getLogService() != null ? rule.getLogService().getId() : null)
                .serviceName(rule.getLogService() != null ? rule.getLogService().getName() : null)
                .createdBy(rule.getCreatedBy())
                .createdByEmail(createdByEmail)
                .channels(rule.getChannels().stream()
                        .map(ChannelResponse::fromEntity).toList())
                .createdAt(rule.getCreatedAt())
                .updatedAt(rule.getUpdatedAt())
                .build();
    }
}
