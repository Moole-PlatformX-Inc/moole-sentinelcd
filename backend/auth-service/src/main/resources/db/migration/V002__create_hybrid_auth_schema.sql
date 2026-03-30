-- ============================================================================
-- Hybrid authentication schema:
-- - local_credentials (admin local username/password only)
-- - auth_settings (toggles for local vs enterprise SSO)
-- - oidc_provider_configs (OIDC provider configuration for Enterprise SSO)
-- - user_identities (mapping of authenticated OIDC identities to platform users)
-- - audit_logs (persisted authentication/audit events)
-- ============================================================================

-- Ensure columns exist on users for forward compatibility.
ALTER TABLE users ADD COLUMN IF NOT EXISTS username VARCHAR(255) UNIQUE;
ALTER TABLE users ADD COLUMN IF NOT EXISTS display_name VARCHAR(255);
ALTER TABLE users ADD COLUMN IF NOT EXISTS status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE';

-- ----------------------------------------------------------------------------
-- local_credentials: only for admin local login (platform users are RBAC-managed).
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS local_credentials (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    password_hash VARCHAR(255) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    last_password_change_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_local_credentials_user UNIQUE (user_id)
);

CREATE INDEX IF NOT EXISTS idx_local_credentials_user_id ON local_credentials(user_id);
CREATE INDEX IF NOT EXISTS idx_local_credentials_enabled ON local_credentials(enabled);

-- ----------------------------------------------------------------------------
-- user_identities: store mapping between OIDC identity and platform user.
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS user_identities (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    identity_type VARCHAR(50) NOT NULL,
    provider_name VARCHAR(100) NOT NULL,
    provider_subject VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL,
    email_verified BOOLEAN NOT NULL DEFAULT FALSE,
    linked_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    last_login_at TIMESTAMPTZ,
    CONSTRAINT uq_user_identity_provider_sub UNIQUE(provider_name, provider_subject)
);

CREATE INDEX IF NOT EXISTS idx_user_identities_user_id ON user_identities(user_id);

-- ----------------------------------------------------------------------------
-- auth_settings: singleton-style configuration (scope_type/scope_id for future multi-tenancy).
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS auth_settings (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    scope_type VARCHAR(50) NOT NULL,
    scope_id UUID NULL,
    admin_local_login_enabled BOOLEAN NOT NULL,
    enterprise_sso_enabled BOOLEAN NOT NULL,
    oidc_enabled BOOLEAN NOT NULL,
    identity_platform_enabled BOOLEAN NOT NULL,
    enforce_sso_for_non_admin BOOLEAN NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_auth_settings_scope UNIQUE(scope_type, scope_id)
);

-- ----------------------------------------------------------------------------
-- oidc_provider_configs: extensible for multiple providers.
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS oidc_provider_configs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    auth_settings_id UUID NOT NULL REFERENCES auth_settings(id) ON DELETE CASCADE,
    provider_name VARCHAR(100) NOT NULL,
    client_id VARCHAR(255) NOT NULL,
    client_secret_ref VARCHAR(255),
    issuer_uri VARCHAR(255) NOT NULL,
    authorization_uri VARCHAR(255),
    token_uri VARCHAR(255),
    jwks_uri VARCHAR(255),
    userinfo_uri VARCHAR(255),
    scopes_json JSONB NOT NULL DEFAULT '[]'::JSONB,
    hosted_domain VARCHAR(255),
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_oidc_provider_auth UNIQUE(auth_settings_id, provider_name)
);

-- ----------------------------------------------------------------------------
-- audit_logs: persisted audit events for auth flows.
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS audit_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    actor_user_id UUID NULL REFERENCES users(id) ON DELETE SET NULL,
    action VARCHAR(100) NOT NULL,
    entity_type VARCHAR(100) NOT NULL,
    entity_id VARCHAR(255),
    request_payload_json JSONB NOT NULL DEFAULT '{}'::JSONB,
    response_payload_json JSONB,
    status VARCHAR(50) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_audit_logs_actor ON audit_logs(actor_user_id);
CREATE INDEX IF NOT EXISTS idx_audit_logs_action ON audit_logs(action);

-- ----------------------------------------------------------------------------
-- Seed default auth_settings + (placeholder) OIDC provider config.
-- ----------------------------------------------------------------------------
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM auth_settings WHERE scope_type = 'GLOBAL' AND scope_id IS NULL) THEN
        INSERT INTO auth_settings(
            id,
            scope_type,
            scope_id,
            admin_local_login_enabled,
            enterprise_sso_enabled,
            oidc_enabled,
            identity_platform_enabled,
            enforce_sso_for_non_admin,
            created_at,
            updated_at
        )
        VALUES (
            gen_random_uuid(),
            'GLOBAL',
            NULL,
            TRUE,
            TRUE,
            TRUE,
            TRUE,
            TRUE,
            NOW(),
            NOW()
        );
    END IF;
END $$;

-- Seed an admin-only local credential record.
-- We intentionally create local_credentials ONLY for PLATFORM_ADMIN accounts.
INSERT INTO local_credentials(user_id, password_hash, enabled, last_password_change_at, created_at, updated_at)
SELECT
    u.id,
    u.password_hash,
    TRUE,
    NOW(),
    NOW(),
    NOW()
FROM users u
JOIN user_roles ur ON ur.user_id = u.id
JOIN roles r ON r.id = ur.role_id
WHERE r.name = 'PLATFORM_ADMIN'
  AND NOT EXISTS (SELECT 1 FROM local_credentials lc WHERE lc.user_id = u.id);

