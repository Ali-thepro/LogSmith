package com.logsmith.core.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

@Entity
@Table(name = "alert_notification_channels")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AlertNotificationChannel extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "alert_rule_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private AlertRule alertRule;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NotificationChannelType type;

    @Column(nullable = false, length = 512)
    private String target;
}
