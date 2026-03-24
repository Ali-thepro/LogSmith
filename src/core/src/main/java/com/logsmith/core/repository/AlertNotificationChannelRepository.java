package com.logsmith.core.repository;

import com.logsmith.core.entity.AlertNotificationChannel;
import com.logsmith.core.entity.AlertRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface AlertNotificationChannelRepository extends JpaRepository<AlertNotificationChannel, UUID> {

    List<AlertNotificationChannel> findByAlertRule(AlertRule alertRule);
}
