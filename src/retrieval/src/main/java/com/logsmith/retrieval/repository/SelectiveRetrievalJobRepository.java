package com.logsmith.retrieval.repository;

import com.logsmith.retrieval.entity.RetrievalJobStatus;
import com.logsmith.retrieval.entity.SelectiveRetrievalJob;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SelectiveRetrievalJobRepository extends JpaRepository<SelectiveRetrievalJob, UUID> {

    @Query(value = """
            SELECT * FROM selective_retrieval_jobs
            WHERE status = 'QUEUED'
            ORDER BY created_at
            LIMIT 1
            FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    Optional<SelectiveRetrievalJob> claimNextQueuedJob();

    Optional<SelectiveRetrievalJob> findByIdAndTenantId(UUID id, UUID tenantId);

    Page<SelectiveRetrievalJob> findByTenantIdAndServiceIdAndStatusIn(
            UUID tenantId,
            UUID serviceId,
            Collection<RetrievalJobStatus> statuses,
            Pageable pageable
    );

    Page<SelectiveRetrievalJob> findByTenantIdAndServiceId(UUID tenantId, UUID serviceId, Pageable pageable);

    Page<SelectiveRetrievalJob> findByTenantIdAndStatusIn(UUID tenantId, Collection<RetrievalJobStatus> statuses, Pageable pageable);

    Page<SelectiveRetrievalJob> findByTenantId(UUID tenantId, Pageable pageable);

    long countByTenantIdAndStatusIn(UUID tenantId, Collection<RetrievalJobStatus> statuses);

    long countByStatusIn(Collection<RetrievalJobStatus> statuses);

    @Query("""
            select j from SelectiveRetrievalJob j
            where j.status = :status and j.expiresAt <= :now
            """)
    List<SelectiveRetrievalJob> findExpiredByStatus(@Param("status") RetrievalJobStatus status, @Param("now") Instant now);

    @Query("""
            select j from SelectiveRetrievalJob j
            where j.status = :status and j.deleteAttemptedAt is not null and j.deleteAttemptedAt <= :before
            """)
    List<SelectiveRetrievalJob> findDeleteFailedBefore(@Param("status") RetrievalJobStatus status, @Param("before") Instant before);

    @Query("""
            select j from SelectiveRetrievalJob j
            where j.status = :status and j.updatedAt <= :before
            """)
    List<SelectiveRetrievalJob> findByStatusUpdatedBefore(@Param("status") RetrievalJobStatus status, @Param("before") Instant before);

    @Query("""
            select j from SelectiveRetrievalJob j
            where j.status = :status and j.lastHeartbeatAt is not null and j.lastHeartbeatAt <= :before
            """)
    List<SelectiveRetrievalJob> findStaleRunningJobs(@Param("status") RetrievalJobStatus status, @Param("before") Instant before);
}
