package com.logsmith.core.dto.request;

import com.logsmith.core.entity.NotificationChannelType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChannelRequest {

    @NotNull(message = "Channel type is required")
    private NotificationChannelType type;

    @NotBlank(message = "Channel target is required")
    private String target;
}
