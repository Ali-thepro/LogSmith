package com.logsmith.retrieval.service;

import com.logsmith.retrieval.entity.SelectiveRetrievalJob;
import com.logsmith.retrieval.exception.RetrievalApiException;
import com.logsmith.shared.security.TenantContextHolder;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class JobOwnershipGuard {

    public void assertCanAccess(SelectiveRetrievalJob job) {
        String userId = TenantContextHolder.getUserId();
        if (userId == null || userId.isBlank()) {
            throw new RetrievalApiException(HttpStatus.FORBIDDEN, "User context is missing");
        }

        boolean owner = UUID.fromString(userId).equals(job.getRequestedByUserId());
        if (!owner && !TenantContextHolder.isAdmin()) {
            throw new RetrievalApiException(HttpStatus.FORBIDDEN, "Access denied for this retrieval job");
        }
    }
}
