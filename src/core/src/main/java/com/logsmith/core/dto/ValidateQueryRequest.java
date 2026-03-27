package com.logsmith.core.dto;

import jakarta.validation.constraints.NotBlank;

public record ValidateQueryRequest(
        @NotBlank String query
) {}
