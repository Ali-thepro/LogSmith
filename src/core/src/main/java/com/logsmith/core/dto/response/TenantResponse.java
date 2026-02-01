package com.logsmith.core.dto.response;

import com.logsmith.core.entity.Tenant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TenantResponse {
    private UUID id;
    private String keycloakOrgId;  // Use this for X-Tenant-Id header
    private String name;
    private String alias;
    private List<String> domains;
    private Integer hotRetentionDays;
    private Integer coldRetentionDays;
    private Boolean isActive;
    private Instant createdAt;
    private Instant updatedAt;

    public static TenantResponse fromEntity(Tenant tenant) {
        return TenantResponse.builder()
                .id(tenant.getId())
                .keycloakOrgId(tenant.getKeycloakOrgId())
                .name(tenant.getName())
                .alias(tenant.getAlias())
                .domains(tenant.getDomains())
                .hotRetentionDays(tenant.getHotRetentionDays())
                .coldRetentionDays(tenant.getColdRetentionDays())
                .isActive(tenant.getIsActive())
                .createdAt(tenant.getCreatedAt())
                .updatedAt(tenant.getUpdatedAt())
                .build();
    }
}
