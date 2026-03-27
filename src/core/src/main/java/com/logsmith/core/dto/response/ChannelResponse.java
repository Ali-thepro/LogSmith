package com.logsmith.core.dto.response;

import com.logsmith.core.entity.AlertNotificationChannel;
import com.logsmith.core.entity.NotificationChannelType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChannelResponse {

    private UUID id;
    private NotificationChannelType type;
    private String target;

    public static ChannelResponse fromEntity(AlertNotificationChannel channel) {
        return ChannelResponse.builder()
                .id(channel.getId())
                .type(channel.getType())
                .target(channel.getTarget())
                .build();
    }
}
