package com.logsmith.core.dto.response;

import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class IngestionKeyResponse {
    private UUID id;
    private String name;
    private String key;
    private String keyPrefix;
    private UUID serviceId;
    private Instant createdAt;
}
