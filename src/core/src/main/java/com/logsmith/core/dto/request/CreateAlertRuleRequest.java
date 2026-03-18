package com.logsmith.core.dto.request;

import com.logsmith.core.entity.AlertType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateAlertRuleRequest {

    @NotBlank(message = "Name is required")
    private String name;

    private String description;

    @NotNull(message = "Alert type is required")
    private AlertType type;

    private UUID serviceId;

    @NotBlank(message = "Query is required")
    private String query;

    private Long threshold;

    @NotNull(message = "Window is required")
    @Min(value = 60, message = "Minimum window is 60 seconds")
    @Max(value = 86400, message = "Maximum window is 24 hours")
    private Integer windowSeconds;

    @NotNull(message = "Cooldown is required")
    @Min(value = 60, message = "Minimum cooldown is 60 seconds")
    @Max(value = 86400, message = "Maximum cooldown is 24 hours")
    private Integer cooldownSeconds;

    @NotNull(message = "At least one channel is required")
    @Size(min = 1, message = "At least one channel is required")
    @Valid
    private List<ChannelRequest> channels;
}
