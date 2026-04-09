package com.logsmith.alerting.service;

import com.logsmith.alerting.entity.AlertNotificationChannel;
import com.logsmith.alerting.entity.AlertRule;
import com.logsmith.alerting.entity.AlertType;
import com.logsmith.alerting.entity.LogService;
import com.logsmith.alerting.entity.NotificationChannelType;
import com.logsmith.alerting.entity.NotificationStatus;
import com.logsmith.alerting.entity.Tenant;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AlertNotificationDispatcherTest {

    @Test
    void dispatchReturnsSuccessWhenAllEmailsSucceed() {
        EmailNotifier notifier = mock(EmailNotifier.class);
        when(notifier.send(eq("a@x.com"), any())).thenReturn(true);
        when(notifier.send(eq("b@x.com"), any())).thenReturn(true);
        AlertNotificationDispatcher dispatcher = new AlertNotificationDispatcher(notifier);

        NotificationStatus status = dispatcher.dispatch(
                sampleRule(),
                List.of(channel("a@x.com"), channel("b@x.com")),
                new AlertEvaluator.EvaluationResult(true, 123L),
                Instant.now()
        );

        assertThat(status).isEqualTo(NotificationStatus.SUCCESS);
    }

    @Test
    void dispatchReturnsPartialFailureWhenSomeEmailsFail() {
        EmailNotifier notifier = mock(EmailNotifier.class);
        when(notifier.send(eq("a@x.com"), any())).thenReturn(true);
        when(notifier.send(eq("b@x.com"), any())).thenReturn(false);
        AlertNotificationDispatcher dispatcher = new AlertNotificationDispatcher(notifier);

        NotificationStatus status = dispatcher.dispatch(
                sampleRule(),
                List.of(channel("a@x.com"), channel("b@x.com")),
                new AlertEvaluator.EvaluationResult(true, 123L),
                Instant.now()
        );

        assertThat(status).isEqualTo(NotificationStatus.PARTIAL_FAILURE);
    }

    @Test
    void dispatchReturnsFailedWhenAllEmailsFail() {
        EmailNotifier notifier = mock(EmailNotifier.class);
        when(notifier.send(eq("a@x.com"), any())).thenReturn(false);
        when(notifier.send(eq("b@x.com"), any())).thenReturn(false);
        AlertNotificationDispatcher dispatcher = new AlertNotificationDispatcher(notifier);

        NotificationStatus status = dispatcher.dispatch(
                sampleRule(),
                List.of(channel("a@x.com"), channel("b@x.com")),
                new AlertEvaluator.EvaluationResult(true, 123L),
                Instant.now()
        );

        assertThat(status).isEqualTo(NotificationStatus.FAILED);
    }

    private AlertRule sampleRule() {
        Tenant tenant = new Tenant();
        tenant.setAlias("tenant-a");

        LogService service = new LogService();
        service.setName("payments");

        AlertRule rule = new AlertRule();
        rule.setId(UUID.randomUUID());
        rule.setName("High Errors");
        rule.setType(AlertType.THRESHOLD);
        rule.setTenant(tenant);
        rule.setLogService(service);
        rule.setQuery("level:ERROR");
        rule.setThreshold(100L);
        rule.setWindowSeconds(300);
        return rule;
    }

    private AlertNotificationChannel channel(String target) {
        AlertNotificationChannel ch = new AlertNotificationChannel();
        ch.setType(NotificationChannelType.EMAIL);
        ch.setTarget(target);
        return ch;
    }
}
