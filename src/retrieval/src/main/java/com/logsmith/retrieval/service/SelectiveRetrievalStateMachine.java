package com.logsmith.retrieval.service;

import com.logsmith.retrieval.entity.RetrievalJobStatus;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class SelectiveRetrievalStateMachine {

    public boolean canTransition(RetrievalJobStatus from, RetrievalJobStatus to) {
        return switch (from) {
            case QUEUED -> Set.of(RetrievalJobStatus.RUNNING, RetrievalJobStatus.CANCELLING).contains(to);
            case RUNNING -> Set.of(
                    RetrievalJobStatus.COMPLETED,
                    RetrievalJobStatus.FAILED,
                    RetrievalJobStatus.CANCELLING,
                    RetrievalJobStatus.QUEUED
            ).contains(to);
            case CANCELLING -> Set.of(RetrievalJobStatus.CANCELLED, RetrievalJobStatus.DELETE_FAILED).contains(to);
            case COMPLETED -> RetrievalJobStatus.DELETING == to;
            case FAILED -> RetrievalJobStatus.DELETING == to;
            case DELETING -> Set.of(RetrievalJobStatus.EXPIRED, RetrievalJobStatus.DELETE_FAILED).contains(to);
            case DELETE_FAILED -> Set.of(RetrievalJobStatus.EXPIRED, RetrievalJobStatus.CANCELLED, RetrievalJobStatus.DELETING).contains(to);
            case CANCELLED, EXPIRED -> false;
        };
    }
}
