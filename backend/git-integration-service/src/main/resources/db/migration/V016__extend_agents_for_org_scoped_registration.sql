-- Extend agents from cluster-scoped runtime agents to organization-scoped deployment agents.
-- Keep backwards compatibility by backfilling org_id from clusters.

ALTER TABLE agents
    ADD COLUMN org_id UUID,
    ADD COLUMN agent_name VARCHAR(255),
    ADD COLUMN version VARCHAR(64),
    ADD COLUMN registration_token_hash VARCHAR(128),
    ADD COLUMN certificate_thumbprint VARCHAR(128),
    ADD COLUMN allowed_namespaces_json JSONB NOT NULL DEFAULT '[]'::jsonb,
    ADD COLUMN allowed_operations_json JSONB NOT NULL DEFAULT '[]'::jsonb,
    ADD COLUMN supported_environments_json JSONB NOT NULL DEFAULT '[]'::jsonb,
    ADD COLUMN application_label VARCHAR(64) NOT NULL DEFAULT 'default',
    ADD COLUMN startup_metadata_json JSONB NOT NULL DEFAULT '{}'::jsonb,
    ADD COLUMN local_dev_mode BOOLEAN NOT NULL DEFAULT FALSE;

-- Backfill org_id for existing rows.
UPDATE agents a
SET org_id = c.org_id
FROM clusters c
WHERE a.cluster_id = c.id
  AND a.org_id IS NULL;

-- Backfill agent_name from existing name column for existing rows.
UPDATE agents
SET agent_name = name
WHERE agent_name IS NULL;

-- Allow org-level agents without a cluster binding.
ALTER TABLE agents
    ALTER COLUMN cluster_id DROP NOT NULL;

-- Require org_id for all agents (org-scoped registration model).
ALTER TABLE agents
    ALTER COLUMN org_id SET NOT NULL;

ALTER TABLE agents
    ADD CONSTRAINT fk_agents_org_id FOREIGN KEY (org_id) REFERENCES organizations(id) ON DELETE CASCADE;

CREATE INDEX idx_agents_org_id ON agents(org_id);
CREATE INDEX idx_agents_status ON agents(status);

-- Prefer (org_id, agent_name) as a stable human identity; allow reuse of the legacy "name".
CREATE UNIQUE INDEX IF NOT EXISTS uq_agents_org_agent_name ON agents(org_id, agent_name);
