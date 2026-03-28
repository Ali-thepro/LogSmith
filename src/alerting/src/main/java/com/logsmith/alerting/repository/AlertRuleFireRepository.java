package com.logsmith.alerting.repository;

import com.logsmith.alerting.entity.AlertRuleFire;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface AlertRuleFireRepository extends JpaRepository<AlertRuleFire, UUID> {
}
