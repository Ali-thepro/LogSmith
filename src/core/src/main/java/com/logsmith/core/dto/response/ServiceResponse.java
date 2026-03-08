package com.logsmith.core.dto.response;

import com.logsmith.core.entity.LogService;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ServiceResponse {

    private UUID id;
    private UUID tenantId;
    private String name;
    private String description;
    private UUID parserProfileId;
    private int ingestionKeyCount;
    private Instant createdAt;
    private Instant updatedAt;

    public static ServiceResponse fromEntity(LogService logService, UUID parserProfileId, int ingestionKeyCount) {
        return ServiceResponse.builder()
                .id(logService.getId())
                .tenantId(logService.getTenant().getId())
                .name(logService.getName())
                .description(logService.getDescription())
                .parserProfileId(parserProfileId)
                .ingestionKeyCount(ingestionKeyCount)
                .createdAt(logService.getCreatedAt())
                .updatedAt(logService.getUpdatedAt())
                .build();
    }
}
