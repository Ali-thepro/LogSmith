package com.logsmith.retrieval.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "selective_retrieval_jobs")
@Getter
@Setter
public class SelectiveRetrievalJob {

    @Id
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "service_id", nullable = false)
    private UUID serviceId;

    @Column(name = "requested_by_user_id", nullable = false)
    private UUID requestedByUserId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private RetrievalJobStatus status;

    @Column(name = "from_ts", nullable = false)
    private Instant fromTs;

    @Column(name = "to_ts", nullable = false)
    private Instant toTs;

    @Column(name = "ttl_hours", nullable = false)
    private int ttlHours;

    @Column(name = "max_records")
    private Long maxRecords;

    @Column(name = "restore_index", nullable = false, unique = true)
    private String restoreIndex;

    @Column(name = "records_scanned", nullable = false)
    private long recordsScanned = 0;

    @Column(name = "records_matched", nullable = false)
    private long recordsMatched = 0;

    @Column(name = "records_indexed", nullable = false)
    private long recordsIndexed = 0;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "source_cursor")
    private String sourceCursor;

    @Column(name = "last_heartbeat_at")
    private Instant lastHeartbeatAt;

    @Column(name = "cancellation_requested", nullable = false)
    private boolean cancellationRequested = false;

    @Column(name = "retry_count", nullable = false)
    private int retryCount = 0;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "delete_attempted_at")
    private Instant deleteAttemptedAt;

    @Column(name = "delete_error_message", columnDefinition = "TEXT")
    private String deleteErrorMessage;

    @Column(name = "truncated", nullable = false)
    private boolean truncated = false;

    @Version
    @Column(name = "version", nullable = false)
    private long version = 0;
}
