-- Maps IdP group identifiers (e.g. Google Workspace group email or custom claim values)
-- to platform roles. organization_id NULL = global mapping (applies to every SSO login).
-- Per-organization rows apply when future org context is wired into the SSO callback.

CREATE TABLE IF NOT EXISTS oidc_group_role_mappings (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NULL,
    external_group_key VARCHAR(512) NOT NULL,
    role_name VARCHAR(50) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_oidc_grp_role_name CHECK (
        role_name IN ('DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')
    )
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_oidc_grp_global
    ON oidc_group_role_mappings (external_group_key, role_name)
    WHERE organization_id IS NULL;

CREATE UNIQUE INDEX IF NOT EXISTS uq_oidc_grp_org
    ON oidc_group_role_mappings (organization_id, external_group_key, role_name)
    WHERE organization_id IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_oidc_grp_external_key ON oidc_group_role_mappings (external_group_key);
