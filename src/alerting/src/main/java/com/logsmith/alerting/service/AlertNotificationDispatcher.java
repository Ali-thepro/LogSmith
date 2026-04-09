package com.logsmith.alerting.service;

import com.logsmith.alerting.dto.AlertNotificationPayload;
import com.logsmith.alerting.entity.AlertNotificationChannel;
import com.logsmith.alerting.entity.AlertRule;
import com.logsmith.alerting.entity.NotificationChannelType;
import com.logsmith.alerting.entity.NotificationStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class AlertNotificationDispatcher {
    private final EmailNotifier emailNotifier;

    public NotificationStatus dispatch(
            AlertRule rule,
            List<AlertNotificationChannel> channels,
            AlertEvaluator.EvaluationResult result,
            Instant firedAt
    ) {
        AlertNotificationPayload payload = new AlertNotificationPayload(
                rule.getId(),
                rule.getName(),
                rule.getType(),
                rule.getTenant().getAlias(),
                rule.getLogService() != null ? rule.getLogService().getName() : "All Services",
                rule.getQuery(),
                rule.getThreshold(),
                result.eventCount(),
                rule.getWindowSeconds(),
                firedAt,
                false
        );

        int total = 0;
        int successes = 0;
        for (AlertNotificationChannel channel : channels) {
            if (channel.getType() == NotificationChannelType.EMAIL) {
                total++;
                if (emailNotifier.send(channel.getTarget(), payload)) {
                    successes++;
                }
            }
        }

        if (total == 0) {
            return NotificationStatus.SUCCESS;
        }
        if (successes == total) {
            return NotificationStatus.SUCCESS;
        }
        if (successes == 0) {
            return NotificationStatus.FAILED;
        }
        return NotificationStatus.PARTIAL_FAILURE;
    }
}
