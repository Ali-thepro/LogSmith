package com.logsmith.core.dto.response;

import com.logsmith.core.entity.TenantRole;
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
public class RoleResponse {

    private UUID id;
    private String name;
    private String description;
    private Boolean isSystem;
    private Boolean isImmutable;
    private List<PermissionResponse> permissions;
    private Instant createdAt;
    private Instant updatedAt;

    public static RoleResponse fromEntity(TenantRole role) {
        return RoleResponse.builder()
                .id(role.getId())
                .name(role.getName())
                .description(role.getDescription())
                .isSystem(role.getIsSystem())
                .isImmutable(role.getIsImmutable())
                .permissions(role.getPermissions().stream()
                        .map(PermissionResponse::fromEntity)
                        .toList())
                .createdAt(role.getCreatedAt())
                .updatedAt(role.getUpdatedAt())
                .build();
    }
}
