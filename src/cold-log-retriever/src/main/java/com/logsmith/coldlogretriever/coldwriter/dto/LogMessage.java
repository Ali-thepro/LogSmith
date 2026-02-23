package com.logsmith.coldlogretriever.coldwriter.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LogMessage {
    private UUID serviceId;
    private UUID parserProfileId;
    private Object payload;
}
