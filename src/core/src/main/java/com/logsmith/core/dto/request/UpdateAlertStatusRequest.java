package com.logsmith.core.dto.request;

import com.logsmith.core.entity.AlertStatus;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateAlertStatusRequest {

    @NotNull(message = "Status is required")
    private AlertStatus status;
}
