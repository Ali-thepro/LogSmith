package com.logsmith.core.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class IngestionKeyRequest {
    @NotBlank(message = "Name is required")
    private String name;

    @NotNull(message = "Log Service ID is required")
    private UUID logServiceId;
}
