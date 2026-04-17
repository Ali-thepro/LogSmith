package com.logsmith.core.service;

import com.logsmith.core.dto.request.ChannelRequest;
import com.logsmith.core.dto.request.CreateAlertRuleRequest;
import com.logsmith.core.dto.request.UpdateAlertRuleRequest;
import com.logsmith.core.dto.request.UpdateAlertStatusRequest;
import com.logsmith.core.dto.response.AlertFireStatsResponse;
import com.logsmith.core.dto.response.AlertFireSummaryResponse;
import com.logsmith.core.dto.response.AlertRuleFireResponse;
import com.logsmith.core.dto.response.AlertRuleResponse;
import com.logsmith.core.dto.response.RecentAlertFireResponse;
import com.logsmith.core.entity.NotificationStatus;
import com.logsmith.core.entity.AlertNotificationChannel;
import com.logsmith.core.entity.AlertRule;
import com.logsmith.core.entity.AlertType;
import com.logsmith.core.entity.LogService;
import com.logsmith.core.entity.Tenant;
import com.logsmith.core.entity.User;
import com.logsmith.core.exception.ApiException;
import com.logsmith.core.exception.ErrorCode;
import com.logsmith.core.repository.AlertRuleFireRepository;
import com.logsmith.core.repository.AlertRuleRepository;
import com.logsmith.core.repository.LogServiceRepository;
import com.logsmith.core.repository.UserRepository;
import com.logsmith.shared.security.TenantContextHolder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AlertRuleService {

    private final AlertRuleRepository alertRuleRepository;
    private final AlertRuleFireRepository fireRepository;
    private final TenantService tenantService;
    private final LogServiceRepository logServiceRepository;
    private final UserRepository userRepository;

    @Transactional
    public AlertRuleResponse createAlertRule(CreateAlertRuleRequest request) {
        Tenant tenant = tenantService.getCurrentTenantEntity();
        String userId = TenantContextHolder.getUserId();

        if (request.getType() != AlertType.THRESHOLD && request.getType() != AlertType.SILENCE) {
            throw new ApiException(ErrorCode.ALERT_RULE_INVALID_TYPE);
        }

        if (request.getType() == AlertType.THRESHOLD &&
                (request.getThreshold() == null || request.getThreshold() < 0)) {
            throw new ApiException(ErrorCode.ALERT_RULE_THRESHOLD_REQUIRED);
        }

        if (alertRuleRepository.existsByNameAndTenant(request.getName(), tenant)) {
            throw new ApiException(ErrorCode.ALERT_RULE_EXISTS);
        }

        LogService logService = null;
        if (request.getServiceId() != null) {
            logService = logServiceRepository.findByIdAndTenant(request.getServiceId(), tenant)
                    .orElseThrow(() -> new ApiException(ErrorCode.SERVICE_NOT_FOUND));
        }

        AlertRule rule = AlertRule.builder()
                .tenant(tenant)
                .logService(logService)
                .name(request.getName())
                .description(request.getDescription())
                .type(request.getType())
                .query(request.getQuery())
                .threshold(request.getThreshold())
                .windowSeconds(request.getWindowSeconds())
                .cooldownSeconds(request.getCooldownSeconds())
                .createdBy(userId)
                .channels(new ArrayList<>())
                .build();

        for (ChannelRequest ch : request.getChannels()) {
            rule.getChannels().add(AlertNotificationChannel.builder()
                    .alertRule(rule).type(ch.getType()).target(ch.getTarget()).build());
        }

        rule = alertRuleRepository.save(rule);
        log.info("Created alert rule: {} for tenant: {}", rule.getId(), tenant.getId());

        String email = resolveEmail(userId);
        return AlertRuleResponse.fromEntity(rule, email);
    }

    @Transactional(readOnly = true)
    public Page<AlertRuleResponse> getAlertRules(Pageable pageable) {
        Tenant tenant = tenantService.getCurrentTenantEntity();

        Page<UUID> idPage = alertRuleRepository.findIdsByTenant(tenant, pageable);
        if (idPage.isEmpty()) {
            return new PageImpl<>(Collections.emptyList(), pageable, idPage.getTotalElements());
        }

        List<AlertRule> rules = alertRuleRepository.findAllByIdWithRelations(idPage.getContent());
        Map<UUID, AlertRule> ruleMap = rules.stream()
                .collect(Collectors.toMap(AlertRule::getId, Function.identity()));

        List<AlertRuleResponse> ordered = idPage.getContent().stream()
                .map(ruleMap::get)
                .map(rule -> AlertRuleResponse.fromEntity(rule, resolveEmail(rule.getCreatedBy())))
                .collect(Collectors.toList());

        return new PageImpl<>(ordered, pageable, idPage.getTotalElements());
    }

    @Transactional(readOnly = true)
    public AlertRuleResponse getAlertRuleById(UUID id) {
        Tenant tenant = tenantService.getCurrentTenantEntity();
        AlertRule rule = alertRuleRepository.findByIdAndTenant(id, tenant)
                .orElseThrow(() -> new ApiException(ErrorCode.ALERT_RULE_NOT_FOUND));
        return AlertRuleResponse.fromEntity(rule, resolveEmail(rule.getCreatedBy()));
    }

    @Transactional
    public AlertRuleResponse updateAlertRule(UUID id, UpdateAlertRuleRequest request) {
        Tenant tenant = tenantService.getCurrentTenantEntity();
        AlertRule rule = alertRuleRepository.findByIdAndTenant(id, tenant)
                .orElseThrow(() -> new ApiException(ErrorCode.ALERT_RULE_NOT_FOUND));

        verifyOwnerOrAdmin(rule);

        if (request.getName() != null) {
            if (!request.getName().equals(rule.getName()) &&
                    alertRuleRepository.existsByNameAndTenant(request.getName(), tenant)) {
                throw new ApiException(ErrorCode.ALERT_RULE_EXISTS);
            }
            rule.setName(request.getName());
        }
        if (request.getDescription() != null) {
            rule.setDescription(request.getDescription());
        }
        if (request.getType() != null) {
            rule.setType(request.getType());
        }
        if (request.getQuery() != null) {
            rule.setQuery(request.getQuery());
        }
        if (request.getThreshold() != null) {
            rule.setThreshold(request.getThreshold());
        }
        if (request.getWindowSeconds() != null) {
            rule.setWindowSeconds(request.getWindowSeconds());
        }
        if (request.getCooldownSeconds() != null) {
            rule.setCooldownSeconds(request.getCooldownSeconds());
        }
        if (request.getServiceId() != null) {
            LogService logService = logServiceRepository.findByIdAndTenant(request.getServiceId(), tenant)
                    .orElseThrow(() -> new ApiException(ErrorCode.SERVICE_NOT_FOUND));
            rule.setLogService(logService);
        }
        if (request.getChannels() != null) {
            rule.getChannels().clear();
            for (ChannelRequest ch : request.getChannels()) {
                rule.getChannels().add(AlertNotificationChannel.builder()
                        .alertRule(rule).type(ch.getType()).target(ch.getTarget()).build());
            }
        }

        rule = alertRuleRepository.save(rule);
        log.info("Updated alert rule: {}", id);
        return AlertRuleResponse.fromEntity(rule, resolveEmail(rule.getCreatedBy()));
    }

    @Transactional
    public void deleteAlertRule(UUID id) {
        Tenant tenant = tenantService.getCurrentTenantEntity();
        AlertRule rule = alertRuleRepository.findByIdAndTenant(id, tenant)
                .orElseThrow(() -> new ApiException(ErrorCode.ALERT_RULE_NOT_FOUND));
        verifyOwnerOrAdmin(rule);
        alertRuleRepository.delete(rule);
        log.info("Deleted alert rule: {}", id);
    }

    @Transactional
    public AlertRuleResponse updateStatus(UUID id, UpdateAlertStatusRequest request) {
        Tenant tenant = tenantService.getCurrentTenantEntity();
        AlertRule rule = alertRuleRepository.findByIdAndTenant(id, tenant)
                .orElseThrow(() -> new ApiException(ErrorCode.ALERT_RULE_NOT_FOUND));
        verifyOwnerOrAdmin(rule);
        rule.setStatus(request.getStatus());
        rule = alertRuleRepository.save(rule);
        log.info("Updated alert rule status: {} -> {}", id, request.getStatus());
        return AlertRuleResponse.fromEntity(rule, resolveEmail(rule.getCreatedBy()));
    }

    @Transactional(readOnly = true)
    public Page<AlertRuleFireResponse> getAlertRuleHistory(UUID id, Pageable pageable) {
        Tenant tenant = tenantService.getCurrentTenantEntity();
        AlertRule rule = alertRuleRepository.findByIdAndTenant(id, tenant)
                .orElseThrow(() -> new ApiException(ErrorCode.ALERT_RULE_NOT_FOUND));
        return fireRepository.findByAlertRuleAndTenantOrderByFiredAtDesc(rule, tenant, pageable)
                .map(AlertRuleFireResponse::fromEntity);
    }

    @Transactional(readOnly = true)
    public List<RecentAlertFireResponse> getRecentFires(int limit) {
        Tenant tenant = tenantService.getCurrentTenantEntity();
        int capped = Math.max(1, Math.min(limit, 100));
        Pageable pageable = PageRequest.of(0, capped,
                Sort.by(Sort.Direction.DESC, "firedAt"));
        return fireRepository.findByTenantOrderByFiredAtDesc(tenant, pageable).stream()
                .map(RecentAlertFireResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public AlertFireSummaryResponse getFireSummary() {
        Tenant tenant = tenantService.getCurrentTenantEntity();
        Instant since = Instant.now().minus(24, ChronoUnit.HOURS);
        long total = fireRepository.countByTenantAndFiredAtAfter(tenant, since);
        long success = fireRepository.countByTenantAndFiredAtAfterAndNotificationStatus(
                tenant, since, NotificationStatus.SUCCESS);
        long failure = fireRepository.countByTenantAndFiredAtAfterAndNotificationStatus(
                tenant, since, NotificationStatus.FAILED);
        return AlertFireSummaryResponse.builder()
                .totalFires24h(total)
                .successCount(success)
                .failureCount(failure)
                .build();
    }

    @Transactional(readOnly = true)
    public AlertFireStatsResponse getRuleFireStats(UUID ruleId) {
        Tenant tenant = tenantService.getCurrentTenantEntity();
        AlertRule rule = alertRuleRepository.findByIdAndTenant(ruleId, tenant)
                .orElseThrow(() -> new ApiException(ErrorCode.ALERT_RULE_NOT_FOUND));
        Instant since = Instant.now().minus(7, ChronoUnit.DAYS);

        long count = fireRepository.countByAlertRuleAndTenantAndFiredAtAfter(rule, tenant, since);
        long success = fireRepository.countByAlertRuleAndTenantAndFiredAtAfterAndNotificationStatus(
                rule, tenant, since, NotificationStatus.SUCCESS);
        Instant lastFired = fireRepository.findLastFiredAtForRule(rule, tenant);
        double successRate = count == 0 ? 0.0 : (double) success / (double) count;

        return AlertFireStatsResponse.builder()
                .fireCount7d(count)
                .lastFiredAt(lastFired)
                .successRate(successRate)
                .build();
    }

    private void verifyOwnerOrAdmin(AlertRule rule) {
        String currentUserId = TenantContextHolder.getUserId();
        boolean isOwner = rule.getCreatedBy().equals(currentUserId);
        boolean isAdmin = TenantContextHolder.isAdmin();
        if (!isOwner && !isAdmin) {
            throw new ApiException(ErrorCode.ALERT_RULE_NOT_OWNER);
        }
    }

    private String resolveEmail(String keycloakUserId) {
        return userRepository.findByKeycloakId(keycloakUserId)
                .map(User::getEmail)
                .orElse(null);
    }
}
