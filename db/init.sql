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


-- Tenant
INSERT INTO tenants (
    keycloak_org_id,
    name,
    alias
) VALUES (
    '8aea931f-5404-40a6-9a1b-bdf782cc07d3',
    'logsmith',
    'acme'
) ON CONFLICT (alias) DO NOTHING;

-- Tenant domain
INSERT INTO tenant_domains (tenant_id, domain)
SELECT id, 'logsmith.com'
FROM tenants
WHERE alias = 'acme'
ON CONFLICT DO NOTHING;

-- Users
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

-- User -> Tenant links
INSERT INTO user_tenants (user_id, tenant_id)
SELECT u.id, t.id
FROM users u
JOIN tenants t ON t.alias = 'acme'
WHERE u.email IN ('user@logsmith.com', 'admin@logsmith.com')
ON CONFLICT DO NOTHING;

