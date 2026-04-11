package com.logsmith.retrieval.service;

import com.logsmith.retrieval.entity.SelectiveRetrievalJob;
import com.logsmith.retrieval.exception.RetrievalApiException;
import com.logsmith.shared.security.TenantContext;
import com.logsmith.shared.security.TenantContextHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JobOwnershipGuardTest {

    private final JobOwnershipGuard guard = new JobOwnershipGuard();

    @AfterEach
    void cleanup() {
        TenantContextHolder.clear();
    }

    @Test
    void shouldAllowOwnerAccess() {
        UUID userId = UUID.randomUUID();
        SelectiveRetrievalJob job = new SelectiveRetrievalJob();
        job.setRequestedByUserId(userId);

        TenantContextHolder.setContext(new TenantContext(
                "tenant",
                "alias",
                userId.toString(),
                "a@b.com",
                Collections.emptyList(),
                Collections.emptyList(),
                Set.of("retrieval:read")
        ));

        assertThatCode(() -> guard.assertCanAccess(job)).doesNotThrowAnyException();
    }

    @Test
    void shouldAllowAdminAccess() {
        SelectiveRetrievalJob job = new SelectiveRetrievalJob();
        job.setRequestedByUserId(UUID.randomUUID());

        TenantContextHolder.setContext(new TenantContext(
                "tenant",
                "alias",
                UUID.randomUUID().toString(),
                "a@b.com",
                Collections.emptyList(),
                java.util.List.of("ADMIN"),
                Set.of("retrieval:read")
        ));

        assertThatCode(() -> guard.assertCanAccess(job)).doesNotThrowAnyException();
    }

    @Test
    void shouldRejectNonOwnerNonAdmin() {
        SelectiveRetrievalJob job = new SelectiveRetrievalJob();
        job.setRequestedByUserId(UUID.randomUUID());

        TenantContextHolder.setContext(new TenantContext(
                "tenant",
                "alias",
                UUID.randomUUID().toString(),
                "a@b.com",
                Collections.emptyList(),
                Collections.emptyList(),
                Set.of("retrieval:read")
        ));

        assertThatThrownBy(() -> guard.assertCanAccess(job))
                .isInstanceOf(RetrievalApiException.class);
    }
}
