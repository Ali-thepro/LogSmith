package com.logsmith.alerting.service;

import com.logsmith.alerting.dto.AlertNotificationPayload;
import com.logsmith.alerting.entity.AlertType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class EmailNotifier {
    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromAddress;

    public boolean send(String toAddress, AlertNotificationPayload payload) {
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setFrom(fromAddress);
            msg.setTo(toAddress);
            msg.setSubject(buildSubject(payload));
            msg.setText(buildBody(payload));
            mailSender.send(msg);
            log.info("Email sent to {} for rule '{}'", toAddress, payload.alertRuleName());
            return true;
        } catch (Exception e) {
            log.error("Email failed to {} for rule '{}': {}", toAddress, payload.alertRuleName(), e.getMessage());
            return false;
        }
    }

    private String buildSubject(AlertNotificationPayload payload) {
        return "[LogSmith] Alert Fired: " + payload.alertRuleName();
    }

    private String buildBody(AlertNotificationPayload payload) {
        StringBuilder sb = new StringBuilder();
        sb.append("Alert Rule: ").append(payload.alertRuleName()).append("\n");
        sb.append("Type: ").append(payload.type());
        if (payload.type() == AlertType.THRESHOLD) {
            sb.append(" (count > ").append(payload.threshold()).append(")");
        }
        sb.append("\n\nService: ").append(payload.serviceName()).append("\n");
        sb.append("Query: ").append(payload.query()).append("\n\n");
        sb.append("Events found: ").append(payload.evaluatedCount()).append("\n");
        sb.append("Time window: Last ").append(formatDuration(payload.windowSeconds())).append("\n");
        sb.append("Fired at: ").append(payload.firedAt()).append("\n\n");
        sb.append("---\nThis is an automated alert from LogSmith.\n");
        return sb.toString();
    }

    private String formatDuration(int seconds) {
        if (seconds >= 3600) {
            return (seconds / 3600) + " hour(s)";
        }
        return (seconds / 60) + " minute(s)";
    }
}
