package com.logsmith.ingest;


public class LogWrapper {
    private String tenantId;
    private Object payload;

    public LogWrapper(String tenantId, Object payload) {
        setTenantId(tenantId);
        setPayload(payload);
    }

    public String getTenantId() {
        return tenantId;
    }

    public Object getPayload() {
        return payload;
    }

    public void setTenantId(String tenantId) {
        this.tenantId = tenantId;
    }

    public void setPayload(Object payload) {
        this.payload = payload;
    }
}

