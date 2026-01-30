package com.logsmith.core.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegistrationResponse {
    private UUID userId;
    private String email;
    private UUID tenantId;
    private String tenantName;
    private String tenantAlias;
    private String message;
}
