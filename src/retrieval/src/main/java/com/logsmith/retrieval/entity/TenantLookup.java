package com.logsmith.retrieval.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;

import java.util.UUID;

@Entity
@Table(name = "tenants")
@Getter
public class TenantLookup {

    @Id
    private UUID id;

    @Column(name = "keycloak_org_id", nullable = false)
    private String keycloakOrgId;

    @Column(name = "cold_retention_days")
    private Integer coldRetentionDays;

    @Column(name = "is_active")
    private Boolean isActive;
}
