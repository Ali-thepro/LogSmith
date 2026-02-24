package com.logsmith.ingest;

import java.util.UUID;

/**
 * Wrapper sent to Kafka from the ingest service.
 * Now includes tenantId so downstream consumers (e.g. coldwriter) can partition by tenant.
 */
public class LogWrapper {
    private UUID tenantId;
    private UUID serviceId;
    private UUID parserProfileId;
    private Object payload;

    public LogWrapper() {
    }

    public LogWrapper(UUID tenantId, UUID serviceId, UUID parserProfileId, Object payload) {
        this.tenantId = tenantId;
        this.serviceId = serviceId;
        this.parserProfileId = parserProfileId;
        this.payload = payload;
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
}
