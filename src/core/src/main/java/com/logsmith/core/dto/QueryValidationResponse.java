package com.logsmith.core.dto;

public record QueryValidationResponse(
        boolean valid,
        String error
) {}
