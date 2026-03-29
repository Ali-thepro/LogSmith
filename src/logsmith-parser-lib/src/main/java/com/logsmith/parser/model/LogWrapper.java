package com.logsmith.parser.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Wrapper sent to Kafka from the ingest service.
 * Includes tenantId so downstream consumers can partition by tenant,
 * and ingestedAt to stamp when LogSmith received the log.
 */
public class LogWrapper {
    private UUID tenantId;
    private UUID serviceId;
    private UUID parserProfileId;
    private Object payload;
    private String ingestedAt;

    public LogWrapper() {
    }

    public LogWrapper(UUID tenantId, UUID serviceId, UUID parserProfileId, Object payload) {
        this.tenantId = tenantId;
        this.serviceId = serviceId;
        this.parserProfileId = parserProfileId;
        this.payload = payload;
        this.ingestedAt = Instant.now().toString();
    }

    public UUID getTenantId() {
        return tenantId;
    }

    public UUID getServiceId() {
        return serviceId;
    }

    public UUID getParserProfileId() {
        return parserProfileId;
    }

    public Object getPayload() {
        return payload;
    }

    public String getIngestedAt() {
        return ingestedAt;
    }

    public void setTenantId(UUID tenantId) {
        this.tenantId = tenantId;
    }

    public void setServiceId(UUID serviceId) {
        this.serviceId = serviceId;
    }

    public void setParserProfileId(UUID parserProfileId) {
        this.parserProfileId = parserProfileId;
    }

    public void setPayload(Object payload) {
        this.payload = payload;
    }

    public void setIngestedAt(String ingestedAt) {
        this.ingestedAt = ingestedAt;
    }
}
