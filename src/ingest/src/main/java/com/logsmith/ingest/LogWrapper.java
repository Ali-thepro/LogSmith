package com.logsmith.ingest;

import java.util.UUID;

public class LogWrapper {
    private UUID serviceId;
    private UUID parserProfileId;
    private Object payload;

    public LogWrapper() {}

    public LogWrapper(UUID serviceId, UUID parserProfileId, Object payload) {
        this.serviceId = serviceId;
        this.parserProfileId = parserProfileId;
        this.payload = payload;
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
