package com.logsmith.alerting.repository;

import com.logsmith.alerting.entity.AlertRule;
import com.logsmith.alerting.entity.AlertStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface AlertRuleRepository extends JpaRepository<AlertRule, UUID> {
    @Query("SELECT DISTINCT r FROM AlertRule r " +
           "LEFT JOIN FETCH r.tenant " +
           "LEFT JOIN FETCH r.logService " +
           "LEFT JOIN FETCH r.channels " +
           "WHERE r.status = :status")
    List<AlertRule> findByStatusWithRelations(@Param("status") AlertStatus status);
}
