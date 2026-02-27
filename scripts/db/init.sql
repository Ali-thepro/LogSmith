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
    format_details JSONB,
    version INTEGER NOT NULL DEFAULT 1,
    timestamp_field VARCHAR(255) NOT NULL,
    timestamp_format VARCHAR(255) NOT NULL,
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
    sample_logs JSONB,
    format_details JSONB,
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

-- ============================================================
-- Seed data: Tenant + Users
-- ============================================================

INSERT INTO tenants (
    keycloak_org_id,
    name,
    alias
) VALUES (
    '8aea931f-5404-40a6-9a1b-bdf782cc07d3',
    'logsmith',
    'acme'
) ON CONFLICT (alias) DO NOTHING;

INSERT INTO tenant_domains (tenant_id, domain)
SELECT id, 'logsmith.com'
FROM tenants
WHERE alias = 'acme'
ON CONFLICT DO NOTHING;

INSERT INTO users (
    keycloak_id,
    email,
    display_name,
    first_name,
    last_name
) VALUES
(
    '62890947-5b70-40b6-b9b8-affa0c588d21',
    'user@logsmith.com',
    'John Doe',
    'John',
    'Doe'
),
(
    '885a744b-6d7c-4eb3-9ccc-d3dce5d466d6',
    'admin@logsmith.com',
    'Admin Admin',
    'Admin',
    'Admin'
)
ON CONFLICT (keycloak_id) DO NOTHING;

INSERT INTO user_tenants (user_id, tenant_id)
SELECT u.id, t.id
FROM users u
JOIN tenants t ON t.alias = 'acme'
WHERE u.email IN ('user@logsmith.com', 'admin@logsmith.com')
ON CONFLICT DO NOTHING;

-- ============================================================
-- Seed data: RBAC permissions (32 total across 9 categories)
-- Note: RbacSeeder also seeds these on app startup (idempotent).
--       This SQL ensures permissions exist before roles are created.
-- ============================================================

INSERT INTO permissions (name, description, category) VALUES
    -- tenant (5)
    ('tenant:read',          'View tenant details',            'tenant'),
    ('tenant:update',        'Update tenant settings',         'tenant'),
    ('tenant:delete',        'Delete tenant',                  'tenant'),
    ('tenant:invite',        'Invite users to tenant',         'tenant'),
    ('tenant:remove_member', 'Remove members from tenant',     'tenant'),
    -- user (3)
    ('user:read',            'View user profiles',             'user'),
    ('user:update',          'Update user profiles',           'user'),
    ('user:manage_roles',    'Assign and remove roles',        'user'),
    -- role (4)
    ('role:read',            'View roles and permissions',     'role'),
    ('role:create',          'Create custom roles',            'role'),
    ('role:update',          'Update role permissions',        'role'),
    ('role:delete',          'Delete custom roles',            'role'),
    -- service (4)
    ('service:read',         'View log services',              'service'),
    ('service:create',       'Create log services',            'service'),
    ('service:update',       'Update log services',            'service'),
    ('service:delete',       'Delete log services',            'service'),
    -- parser (4)
    ('parser:read',          'View parser profiles',           'parser'),
    ('parser:create',        'Create parser profiles',         'parser'),
    ('parser:update',        'Update parser profiles',         'parser'),
    ('parser:delete',        'Delete parser profiles',         'parser'),
    -- ingestion_key (3)
    ('ingestion_key:read',   'View ingestion keys',            'ingestion_key'),
    ('ingestion_key:create', 'Create ingestion keys',          'ingestion_key'),
    ('ingestion_key:revoke', 'Revoke ingestion keys',          'ingestion_key'),
    -- log (2)
    ('log:read',             'View logs',                      'log'),
    ('log:export',           'Export logs',                    'log'),
    -- retrieval (2)
    ('retrieval:read',       'View retrieval jobs',            'retrieval'),
    ('retrieval:restore',    'Restore archived logs',          'retrieval'),
    -- alert (5)
    ('alert:read',           'View alerts',                    'alert'),
    ('alert:create',         'Create alert rules',             'alert'),
    ('alert:update',         'Update alert rules',             'alert'),
    ('alert:delete',         'Delete alert rules',             'alert'),
    ('alert:acknowledge',    'Acknowledge alerts',             'alert')
ON CONFLICT (name) DO NOTHING;

-- ============================================================
-- Seed data: System roles for the 'acme' tenant
-- ============================================================

-- ADMIN (immutable, system)
INSERT INTO tenant_roles (tenant_id, name, description, is_system, is_immutable)
SELECT t.id, 'ADMIN', 'Full administrative access to all tenant resources', true, true
FROM tenants t WHERE t.alias = 'acme'
ON CONFLICT (tenant_id, name) DO NOTHING;

-- OWNER (system)
INSERT INTO tenant_roles (tenant_id, name, description, is_system, is_immutable)
SELECT t.id, 'OWNER', 'Full access except tenant deletion', true, false
FROM tenants t WHERE t.alias = 'acme'
ON CONFLICT (tenant_id, name) DO NOTHING;

-- MANAGER (system)
INSERT INTO tenant_roles (tenant_id, name, description, is_system, is_immutable)
SELECT t.id, 'MANAGER', 'Manages team members, services, parsers, keys, and alerts', true, false
FROM tenants t WHERE t.alias = 'acme'
ON CONFLICT (tenant_id, name) DO NOTHING;

-- DEVELOPER (system)
INSERT INTO tenant_roles (tenant_id, name, description, is_system, is_immutable)
SELECT t.id, 'DEVELOPER', 'View logs, can create and manage services, parsers, and ingestion keys', true, false
FROM tenants t WHERE t.alias = 'acme'
ON CONFLICT (tenant_id, name) DO NOTHING;

-- SRE (system)
INSERT INTO tenant_roles (tenant_id, name, description, is_system, is_immutable)
SELECT t.id, 'SRE', 'View logs and create alerts, can restore archived logs', true, false
FROM tenants t WHERE t.alias = 'acme'
ON CONFLICT (tenant_id, name) DO NOTHING;

-- VIEWER (system)
INSERT INTO tenant_roles (tenant_id, name, description, is_system, is_immutable)
SELECT t.id, 'VIEWER', 'Read-only access to logs and alerts', true, false
FROM tenants t WHERE t.alias = 'acme'
ON CONFLICT (tenant_id, name) DO NOTHING;

-- ============================================================
-- Seed data: Permission assignments per role
-- ============================================================

-- ADMIN gets ALL 32 permissions
INSERT INTO tenant_role_permissions (tenant_role_id, permission_id)
SELECT tr.id, p.id
FROM tenant_roles tr
JOIN tenants t ON tr.tenant_id = t.id
CROSS JOIN permissions p
WHERE t.alias = 'acme' AND tr.name = 'ADMIN'
ON CONFLICT DO NOTHING;

-- OWNER gets all except tenant:delete (31 permissions)
INSERT INTO tenant_role_permissions (tenant_role_id, permission_id)
SELECT tr.id, p.id
FROM tenant_roles tr
JOIN tenants t ON tr.tenant_id = t.id
CROSS JOIN permissions p
WHERE t.alias = 'acme' AND tr.name = 'OWNER' AND p.name != 'tenant:delete'
ON CONFLICT DO NOTHING;

-- MANAGER (27 permissions)
INSERT INTO tenant_role_permissions (tenant_role_id, permission_id)
SELECT tr.id, p.id
FROM tenant_roles tr
JOIN tenants t ON tr.tenant_id = t.id
CROSS JOIN permissions p
WHERE t.alias = 'acme' AND tr.name = 'MANAGER' AND p.name IN (
    'tenant:read', 'tenant:invite', 'tenant:remove_member',
    'user:read', 'user:update', 'user:manage_roles',
    'role:read',
    'service:read', 'service:create', 'service:update', 'service:delete',
    'parser:read', 'parser:create', 'parser:update', 'parser:delete',
    'ingestion_key:read', 'ingestion_key:create', 'ingestion_key:revoke',
    'log:read', 'log:export',
    'retrieval:read', 'retrieval:restore',
    'alert:read', 'alert:create', 'alert:update', 'alert:delete', 'alert:acknowledge'
)
ON CONFLICT DO NOTHING;

-- DEVELOPER (18 permissions)
INSERT INTO tenant_role_permissions (tenant_role_id, permission_id)
SELECT tr.id, p.id
FROM tenant_roles tr
JOIN tenants t ON tr.tenant_id = t.id
CROSS JOIN permissions p
WHERE t.alias = 'acme' AND tr.name = 'DEVELOPER' AND p.name IN (
    'service:read', 'service:create', 'service:update', 'service:delete',
    'parser:read', 'parser:create', 'parser:update', 'parser:delete',
    'ingestion_key:read', 'ingestion_key:create', 'ingestion_key:revoke',
    'log:read', 'log:export',
    'alert:read', 'alert:create', 'alert:update', 'alert:delete', 'alert:acknowledge'
)
ON CONFLICT DO NOTHING;

-- SRE (12 permissions)
INSERT INTO tenant_role_permissions (tenant_role_id, permission_id)
SELECT tr.id, p.id
FROM tenant_roles tr
JOIN tenants t ON tr.tenant_id = t.id
CROSS JOIN permissions p
WHERE t.alias = 'acme' AND tr.name = 'SRE' AND p.name IN (
    'service:read', 'parser:read', 'ingestion_key:read',
    'log:read', 'log:export',
    'retrieval:read', 'retrieval:restore',
    'alert:read', 'alert:create', 'alert:update', 'alert:delete', 'alert:acknowledge'
)
ON CONFLICT DO NOTHING;

-- VIEWER (4 permissions)
INSERT INTO tenant_role_permissions (tenant_role_id, permission_id)
SELECT tr.id, p.id
FROM tenant_roles tr
JOIN tenants t ON tr.tenant_id = t.id
CROSS JOIN permissions p
WHERE t.alias = 'acme' AND tr.name = 'VIEWER' AND p.name IN (
    'tenant:read', 'role:read', 'service:read', 'log:read'
)
ON CONFLICT DO NOTHING;

-- ============================================================
-- Seed data: Assign roles to dev users
-- admin@logsmith.com -> ADMIN role
-- user@logsmith.com  -> DEVELOPER role
-- ============================================================

INSERT INTO user_tenant_roles (user_id, tenant_id, tenant_role_id)
SELECT u.id, t.id, tr.id
FROM users u
JOIN tenants t ON t.alias = 'acme'
JOIN tenant_roles tr ON tr.tenant_id = t.id AND tr.name = 'ADMIN'
WHERE u.email = 'admin@logsmith.com'
ON CONFLICT DO NOTHING;

INSERT INTO user_tenant_roles (user_id, tenant_id, tenant_role_id)
SELECT u.id, t.id, tr.id
FROM users u
JOIN tenants t ON t.alias = 'acme'
JOIN tenant_roles tr ON tr.tenant_id = t.id AND tr.name = 'DEVELOPER'
WHERE u.email = 'user@logsmith.com'
ON CONFLICT DO NOTHING;
