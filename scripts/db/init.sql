DROP DATABASE IF EXISTS keycloak;
CREATE DATABASE keycloak;

-- Enable UUID generation
CREATE EXTENSION IF NOT EXISTS "pgcrypto";

CREATE TABLE IF NOT EXISTS tenants (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    keycloak_org_id VARCHAR(255) NOT NULL UNIQUE,
    name VARCHAR(255) NOT NULL,
    alias VARCHAR(255) NOT NULL UNIQUE,
    hot_retention_days INTEGER DEFAULT 7,
    cold_retention_days INTEGER DEFAULT 90,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS tenant_domains (
    tenant_id UUID NOT NULL,
    domain VARCHAR(255) NOT NULL,
    PRIMARY KEY (tenant_id, domain),
    CONSTRAINT fk_tenant_domains_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenants(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    keycloak_id VARCHAR(255) NOT NULL UNIQUE,
    email VARCHAR(255) NOT NULL,
    display_name VARCHAR(255),
    first_name VARCHAR(255),
    last_name VARCHAR(255),
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS user_tenants (
    user_id UUID NOT NULL,
    tenant_id UUID NOT NULL,
    PRIMARY KEY (user_id, tenant_id),
    CONSTRAINT fk_user_tenants_user
        FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_user_tenants_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenants(id) ON DELETE CASCADE
);


CREATE TABLE IF NOT EXISTS services (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_services_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenants(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS parser_profiles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    service_id UUID NOT NULL UNIQUE,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    parsing_rules JSONB,
    format VARCHAR(50) NOT NULL,
    sample_logs JSONB,
    redaction_rules JSONB,
    version INTEGER NOT NULL DEFAULT 1,
    timestamp_field VARCHAR(255),
    timestamp_format VARCHAR(255),
    timestamp_source VARCHAR(20) NOT NULL DEFAULT 'INGEST_TIME',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_parser_profiles_service
        FOREIGN KEY (service_id) REFERENCES services(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS parser_profile_history (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    parser_profile_id UUID NOT NULL,
    version INTEGER NOT NULL,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    parsing_rules JSONB,
    format VARCHAR(50),
    timestamp_field VARCHAR(255),
    timestamp_format VARCHAR(255),
    timestamp_source VARCHAR(20) DEFAULT 'INGEST_TIME',
    sample_logs JSONB,
    redaction_rules JSONB,
    changed_by VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_parser_history_profile
        FOREIGN KEY (parser_profile_id) REFERENCES parser_profiles(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS ingestion_keys (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    service_id UUID NOT NULL,
    name VARCHAR(255),
    key_prefix VARCHAR(16),
    key_hash VARCHAR(255) NOT NULL UNIQUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_ingestion_keys_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenants(id) ON DELETE CASCADE,
    CONSTRAINT fk_ingestion_keys_service
        FOREIGN KEY (service_id) REFERENCES services(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS alert_rules (
    id UUID PRIMARY KEY,
    tenant_id UUID,
    service_id UUID,
    name VARCHAR(255),
    type VARCHAR(50),
    status VARCHAR(50),
    query TEXT,
    threshold BIGINT,
    window_seconds INTEGER,
    cooldown_seconds INTEGER,
    last_fired_at TIMESTAMPTZ,
    created_by VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_alert_rules_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenants(id) ON DELETE CASCADE,
    CONSTRAINT fk_alert_rules_service
        FOREIGN KEY (service_id) REFERENCES services(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS alert_notification_channels (
    id UUID PRIMARY KEY,
    alert_rule_id UUID,
    type VARCHAR(50),
    target VARCHAR(255),
    CONSTRAINT fk_alert_channels_alert_rule
        FOREIGN KEY (alert_rule_id) REFERENCES alert_rules(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS alert_rule_fires (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    alert_rule_id UUID,
    tenant_id UUID,
    fired_at TIMESTAMPTZ,
    evaluated_count BIGINT,
    window_seconds INTEGER,
    notification_status VARCHAR(50),
    error_message TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_alert_rule_fires_alert_rule
        FOREIGN KEY (alert_rule_id) REFERENCES alert_rules(id) ON DELETE CASCADE,
    CONSTRAINT fk_alert_rule_fires_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenants(id) ON DELETE CASCADE
);


CREATE TABLE IF NOT EXISTS permissions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(255) NOT NULL,
    category VARCHAR(50) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS tenant_roles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(255),
    is_system BOOLEAN NOT NULL DEFAULT false,
    is_immutable BOOLEAN NOT NULL DEFAULT false,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE(tenant_id, name),
    CONSTRAINT fk_tenant_roles_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenants(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS tenant_role_permissions (
    tenant_role_id UUID NOT NULL,
    permission_id UUID NOT NULL,
    PRIMARY KEY (tenant_role_id, permission_id),
    CONSTRAINT fk_trp_role
        FOREIGN KEY (tenant_role_id) REFERENCES tenant_roles(id) ON DELETE CASCADE,
    CONSTRAINT fk_trp_permission
        FOREIGN KEY (permission_id) REFERENCES permissions(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS user_tenant_roles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL,
    tenant_id UUID NOT NULL,
    tenant_role_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE(user_id, tenant_id, tenant_role_id),
    CONSTRAINT fk_utr_user
        FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_utr_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenants(id) ON DELETE CASCADE,
    CONSTRAINT fk_utr_role
        FOREIGN KEY (tenant_role_id) REFERENCES tenant_roles(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_user_tenant_roles_user_tenant ON user_tenant_roles(user_id, tenant_id);
CREATE INDEX IF NOT EXISTS idx_tenant_roles_tenant ON tenant_roles(tenant_id);

CREATE TABLE IF NOT EXISTS selective_retrieval_jobs (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    service_id UUID NOT NULL,
    requested_by_user_id UUID NOT NULL,
    status VARCHAR(32) NOT NULL,
    from_ts TIMESTAMPTZ NOT NULL,
    to_ts TIMESTAMPTZ NOT NULL,
    ttl_hours INT NOT NULL,
    max_records BIGINT,
    restore_index VARCHAR(255) NOT NULL UNIQUE,
    records_scanned BIGINT NOT NULL DEFAULT 0,
    records_matched BIGINT NOT NULL DEFAULT 0,
    records_indexed BIGINT NOT NULL DEFAULT 0,
    source_cursor JSONB,
    last_heartbeat_at TIMESTAMPTZ,
    cancellation_requested BOOLEAN NOT NULL DEFAULT FALSE,
    retry_count INT NOT NULL DEFAULT 0,
    error_message TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    started_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    expires_at TIMESTAMPTZ NOT NULL,
    delete_attempted_at TIMESTAMPTZ,
    delete_error_message TEXT,
    truncated BOOLEAN NOT NULL DEFAULT FALSE,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_retrieval_jobs_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenants(id) ON DELETE CASCADE,
    CONSTRAINT fk_retrieval_jobs_service
        FOREIGN KEY (service_id) REFERENCES services(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_retrieval_jobs_tenant_created_at
    ON selective_retrieval_jobs(tenant_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_retrieval_jobs_tenant_user_created_at
    ON selective_retrieval_jobs(tenant_id, requested_by_user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_retrieval_jobs_status_expires_at
    ON selective_retrieval_jobs(status, expires_at);
CREATE INDEX IF NOT EXISTS idx_retrieval_jobs_service_created_at
    ON selective_retrieval_jobs(service_id, created_at DESC);

CREATE TABLE IF NOT EXISTS cold_retention_cleanup_runs (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    status VARCHAR(32) NOT NULL,
    cutoff_time TIMESTAMPTZ NOT NULL,
    objects_scanned BIGINT NOT NULL DEFAULT 0,
    objects_deleted BIGINT NOT NULL DEFAULT 0,
    objects_skipped BIGINT NOT NULL DEFAULT 0,
    retry_count INT NOT NULL DEFAULT 0,
    error_message TEXT NULL,
    started_at TIMESTAMPTZ NULL,
    completed_at TIMESTAMPTZ NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_cold_retention_runs_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenants(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_cold_retention_runs_tenant_created
    ON cold_retention_cleanup_runs (tenant_id, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_cold_retention_runs_status_created
    ON cold_retention_cleanup_runs (status, created_at DESC);

