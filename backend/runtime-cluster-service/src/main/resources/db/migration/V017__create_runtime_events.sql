CREATE TABLE IF NOT EXISTS runtime_events (
    id UUID PRIMARY KEY,
    org_id UUID NOT NULL,
    app_id UUID NOT NULL REFERENCES runtime_applications(id) ON DELETE CASCADE,
    resource_id UUID NOT NULL REFERENCES runtime_resources(id) ON DELETE CASCADE,

    type VARCHAR(32) NULL,
    reason VARCHAR(255) NULL,
    message TEXT NULL,
    count INT NOT NULL DEFAULT 1,
    first_seen_at TIMESTAMPTZ NULL,
    last_seen_at TIMESTAMPTZ NULL,
    raw_json TEXT NULL,

    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_runtime_events_org_id ON runtime_events(org_id);
CREATE INDEX IF NOT EXISTS idx_runtime_events_app_id ON runtime_events(app_id);
CREATE INDEX IF NOT EXISTS idx_runtime_events_resource_id ON runtime_events(resource_id);
CREATE INDEX IF NOT EXISTS idx_runtime_events_last_seen ON runtime_events(last_seen_at);

