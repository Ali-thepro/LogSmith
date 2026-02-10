package com.logsmith.coldwriter.dto;

import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class LogMessage {
    // Matches the shape of ingest's LogWrapper to deserialize Kafka messages.
    private UUID tenantId;
    private UUID serviceId;
    private UUID parserProfileId;
    private Object payload;
}
