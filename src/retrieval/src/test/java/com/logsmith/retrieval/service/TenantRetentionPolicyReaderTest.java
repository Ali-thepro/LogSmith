package com.logsmith.retrieval.service;

import com.logsmith.retrieval.entity.TenantLookup;
import com.logsmith.retrieval.repository.TenantLookupRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TenantRetentionPolicyReaderTest {

    @Mock
    private TenantLookupRepository tenantLookupRepository;

    @InjectMocks
    private TenantRetentionPolicyReader reader;

    @Test
    void shouldReturnOnlyValidPolicies() throws Exception {
        TenantLookup valid = tenant(UUID.randomUUID(), 30, true);
        TenantLookup invalidDays = tenant(UUID.randomUUID(), 0, true);
        TenantLookup tooHigh = tenant(UUID.randomUUID(), 4000, true);

        when(tenantLookupRepository.findByIsActiveTrueAndColdRetentionDaysIsNotNull())
                .thenReturn(List.of(valid, invalidDays, tooHigh));

        List<TenantRetentionPolicyReader.TenantRetentionPolicy> policies = reader.readActivePolicies();
        assertThat(policies).hasSize(1);
        assertThat(policies.getFirst().tenantId()).isEqualTo(valid.getId());
        assertThat(policies.getFirst().coldRetentionDays()).isEqualTo(30);
    }

    private static TenantLookup tenant(UUID id, Integer days, boolean active) throws Exception {
        TenantLookup tenant = new TenantLookup();
        set(tenant, "id", id);
        set(tenant, "coldRetentionDays", days);
        set(tenant, "isActive", active);
        return tenant;
    }

    private static void set(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }
}
