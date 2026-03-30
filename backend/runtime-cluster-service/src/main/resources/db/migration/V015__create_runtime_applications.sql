CREATE TABLE IF NOT EXISTS runtime_applications (
    id UUID PRIMARY KEY,
    org_id UUID NOT NULL,
    cluster_id UUID NULL,
    application_label VARCHAR(64) NOT NULL DEFAULT 'default',
    name VARCHAR(255) NOT NULL,
    namespace VARCHAR(255) NULL,
    health_status VARCHAR(32) NOT NULL DEFAULT 'UNKNOWN',
    sync_status VARCHAR(32) NOT NULL DEFAULT 'UNKNOWN',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_runtime_apps_org_id ON runtime_applications(org_id);
CREATE INDEX IF NOT EXISTS idx_runtime_apps_cluster_id ON runtime_applications(cluster_id);
CREATE UNIQUE INDEX IF NOT EXISTS uq_runtime_apps_scope ON runtime_applications(org_id, cluster_id, application_label, name, COALESCE(namespace, ''));

