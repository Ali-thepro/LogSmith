package com.logsmith.core.repository;

import com.logsmith.core.entity.AlertRule;
import com.logsmith.core.entity.AlertRuleFire;
import com.logsmith.core.entity.Tenant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface AlertRuleFireRepository extends JpaRepository<AlertRuleFire, UUID> {

    Page<AlertRuleFire> findByAlertRuleAndTenantOrderByFiredAtDesc(
            AlertRule rule, Tenant tenant, Pageable pageable);
}
