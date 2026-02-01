package com.logsmith.core.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "tenants")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Tenant extends BaseEntity {

    @Column(name = "keycloak_org_id", unique = true, nullable = false)
    private String keycloakOrgId;

    @Column(nullable = false)
    private String name;

    @Column(unique = true, nullable = false)
    private String alias;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "tenant_domains", joinColumns = @JoinColumn(name = "tenant_id"))
    @Column(name = "domain")
    @Builder.Default
    private List<String> domains = new ArrayList<>();

    @Column(name = "hot_retention_days")
    @Builder.Default
    private Integer hotRetentionDays = 7;

    @Column(name = "cold_retention_days")
    @Builder.Default
    private Integer coldRetentionDays = 90;

    @Column(name = "is_active")
    @Builder.Default
    private Boolean isActive = true;

    @ManyToMany(mappedBy = "tenants")
    @Builder.Default
    private List<User> users = new ArrayList<>();
}
