package com.logsmith.core.dto.response;

import com.logsmith.core.entity.Tenant;
import com.logsmith.core.entity.User;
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
public class UserResponse {
    private UUID id;
    private String email;
    private String displayName;
    private String firstName;
    private String lastName;
    private List<TenantInfo> tenants;
    private Boolean isActive;
    private Instant createdAt;
    private Instant updatedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TenantInfo {
        private UUID id;
        private String name;
        private String alias;

        public static TenantInfo fromEntity(Tenant tenant) {
            return TenantInfo.builder()
                    .id(tenant.getId())
                    .name(tenant.getName())
                    .alias(tenant.getAlias())
                    .build();
        }
    }

    public static UserResponse fromEntity(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .displayName(user.getDisplayName())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .tenants(user.getTenants().stream()
                        .map(TenantInfo::fromEntity)
                        .toList())
                .isActive(user.getIsActive())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
    }
}
