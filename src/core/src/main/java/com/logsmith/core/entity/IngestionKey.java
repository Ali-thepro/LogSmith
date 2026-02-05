package com.logsmith.core.entity;


import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.util.UUID;

@Entity
@Table(name = "ingestion_keys")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class IngestionKey extends BaseEntity{

    // Many keys belong to one tenant
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tenant_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Tenant tenant;

    // Many keys belong to one log service
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "service_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private LogService logService;

    private String name;

    @Column(name = "key_prefix", length = 16)
    private String keyPrefix;

    // SHA-256 hash of the full key only; full key is never stored.
    @Column(name = "key_hash", nullable = false, unique = true)
    private String keyHash;
}
