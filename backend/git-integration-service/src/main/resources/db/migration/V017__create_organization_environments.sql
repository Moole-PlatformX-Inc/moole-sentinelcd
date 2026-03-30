CREATE TABLE organization_environments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    org_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    environment_name VARCHAR(64) NOT NULL,
    application_label VARCHAR(64) NOT NULL DEFAULT 'default',
    source_type VARCHAR(32) NOT NULL,
    source_agent_id UUID NULL REFERENCES agents(id) ON DELETE SET NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX uq_org_env_unique ON organization_environments(org_id, application_label, environment_name);
CREATE INDEX idx_org_env_org_id ON organization_environments(org_id);
CREATE INDEX idx_org_env_active ON organization_environments(org_id, active);
