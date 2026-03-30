CREATE TABLE deployment_run_resources (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    deployment_run_id UUID NOT NULL REFERENCES deployment_runs(id) ON DELETE CASCADE,
    resource_kind VARCHAR(128) NOT NULL,
    resource_name VARCHAR(512) NOT NULL,
    namespace VARCHAR(253),
    manifest_excerpt TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_deployment_run_resources_run_id ON deployment_run_resources(deployment_run_id);
