package com.logsmith.core.repository;

import com.logsmith.core.entity.AlertRule;
import com.logsmith.core.entity.AlertRuleFire;
import com.logsmith.core.entity.NotificationStatus;
import com.logsmith.core.entity.Tenant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface AlertRuleFireRepository extends JpaRepository<AlertRuleFire, UUID> {

    Page<AlertRuleFire> findByAlertRuleAndTenantOrderByFiredAtDesc(
            AlertRule rule, Tenant tenant, Pageable pageable);

    List<AlertRuleFire> findByTenantOrderByFiredAtDesc(Tenant tenant, Pageable pageable);

    long countByTenantAndFiredAtAfter(Tenant tenant, Instant firedAt);

    long countByTenantAndFiredAtAfterAndNotificationStatus(
            Tenant tenant, Instant firedAt, NotificationStatus status);

    long countByAlertRuleAndTenantAndFiredAtAfter(
            AlertRule rule, Tenant tenant, Instant firedAt);

    long countByAlertRuleAndTenantAndFiredAtAfterAndNotificationStatus(
            AlertRule rule, Tenant tenant, Instant firedAt, NotificationStatus status);

    @Query("SELECT MAX(f.firedAt) FROM AlertRuleFire f "
            + "WHERE f.alertRule = :rule AND f.tenant = :tenant")
    Instant findLastFiredAtForRule(@Param("rule") AlertRule rule,
                                   @Param("tenant") Tenant tenant);
}
