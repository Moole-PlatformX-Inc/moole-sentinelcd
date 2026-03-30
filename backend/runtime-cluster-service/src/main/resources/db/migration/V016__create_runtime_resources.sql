CREATE TABLE IF NOT EXISTS runtime_resources (
    id UUID PRIMARY KEY,
    org_id UUID NOT NULL,
    app_id UUID NOT NULL REFERENCES runtime_applications(id) ON DELETE CASCADE,

    kind VARCHAR(64) NOT NULL,
    api_version VARCHAR(128) NULL,
    resource_uid VARCHAR(128) NULL,
    name VARCHAR(255) NOT NULL,
    namespace VARCHAR(255) NULL,

    labels_json TEXT NULL,
    selector_json TEXT NULL,
    owner_refs_json TEXT NULL,

    health_status VARCHAR(32) NOT NULL DEFAULT 'UNKNOWN',
    sync_status VARCHAR(32) NOT NULL DEFAULT 'UNKNOWN',

    yaml_text TEXT NULL,

    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_runtime_res_org_id ON runtime_resources(org_id);
CREATE INDEX IF NOT EXISTS idx_runtime_res_app_id ON runtime_resources(app_id);
CREATE INDEX IF NOT EXISTS idx_runtime_res_kind ON runtime_resources(kind);
CREATE INDEX IF NOT EXISTS idx_runtime_res_name_ns ON runtime_resources(name, COALESCE(namespace, ''));
CREATE UNIQUE INDEX IF NOT EXISTS uq_runtime_res_scope_uid ON runtime_resources(org_id, COALESCE(resource_uid, ''), kind, name, COALESCE(namespace, ''));

