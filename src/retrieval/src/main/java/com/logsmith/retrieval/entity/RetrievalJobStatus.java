package com.logsmith.retrieval.entity;

public enum RetrievalJobStatus {
    QUEUED,
    RUNNING,
    COMPLETED,
    FAILED,
    CANCELLING,
    CANCELLED,
    DELETING,
    EXPIRED,
    DELETE_FAILED
}
