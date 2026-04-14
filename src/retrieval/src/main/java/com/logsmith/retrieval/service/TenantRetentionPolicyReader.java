package com.logsmith.retrieval.service;

import com.logsmith.retrieval.entity.TenantLookup;
import com.logsmith.retrieval.repository.TenantLookupRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class TenantRetentionPolicyReader {

    private static final int MIN_DAYS = 1;
    private static final int MAX_DAYS = 3650;

    private final TenantLookupRepository tenantLookupRepository;

    public List<TenantRetentionPolicy> readActivePolicies() {
        return tenantLookupRepository.findByIsActiveTrueAndColdRetentionDaysIsNotNull().stream()
                .filter(this::isValidPolicy)
                .map(tenant -> new TenantRetentionPolicy(
                        tenant.getId(),
                        tenant.getColdRetentionDays()
                ))
                .toList();
    }

    private boolean isValidPolicy(TenantLookup tenant) {
        Integer days = tenant.getColdRetentionDays();
        if (days == null || days < MIN_DAYS || days > MAX_DAYS) {
            log.warn("Skipping tenant {} due to invalid coldRetentionDays={}", tenant.getId(), days);
            return false;
        }
        return true;
    }

    public record TenantRetentionPolicy(
            UUID tenantId,
            int coldRetentionDays
    ) {
    }
}
