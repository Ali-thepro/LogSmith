package com.logsmith.core.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateTenantRequest {

    @Size(min = 2, max = 100, message = "Tenant name must be between 2 and 100 characters")
    private String name;

    @Min(value = 1, message = "Hot retention days must be at least 1")
    @Max(value = 365, message = "Hot retention days cannot exceed 365")
    private Integer hotRetentionDays;

    @Min(value = 1, message = "Cold retention days must be at least 1")
    @Max(value = 3650, message = "Cold retention days cannot exceed 3650")
    private Integer coldRetentionDays;

    // Optional - list of domains for the organization
    private List<String> domains;
}
