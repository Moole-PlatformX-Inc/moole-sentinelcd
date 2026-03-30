CREATE TABLE deployment_runs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    repo_id UUID NOT NULL REFERENCES repositories(id) ON DELETE CASCADE,
    cluster_id UUID NOT NULL REFERENCES clusters(id) ON DELETE RESTRICT,
    org_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    status VARCHAR(40) NOT NULL,
    image_tag_override VARCHAR(512),
    namespace_override VARCHAR(253),
    replicas_override INT,
    ingress_host_override VARCHAR(253),
    work_item_json JSONB NOT NULL DEFAULT '{}'::jsonb,
    error_message TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_deployment_runs_repo_id ON deployment_runs(repo_id);
CREATE INDEX idx_deployment_runs_cluster_id ON deployment_runs(cluster_id);
CREATE INDEX idx_deployment_runs_org_id ON deployment_runs(org_id);
CREATE INDEX idx_deployment_runs_status ON deployment_runs(status);
