package com.logsmith.core.dto.request;

import com.logsmith.core.entity.AlertType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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
public class UpdateAlertRuleRequest {

    private String name;

    private String description;

    private AlertType type;

    private UUID serviceId;

    private String query;

    private Long threshold;

    @Min(value = 60, message = "Minimum window is 60 seconds")
    @Max(value = 86400, message = "Maximum window is 24 hours")
    private Integer windowSeconds;

    @Min(value = 60, message = "Minimum cooldown is 60 seconds")
    @Max(value = 86400, message = "Maximum cooldown is 24 hours")
    private Integer cooldownSeconds;

    @Valid
    private List<ChannelRequest> channels;
}
