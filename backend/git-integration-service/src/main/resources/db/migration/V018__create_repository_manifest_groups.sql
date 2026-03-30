CREATE TABLE repository_manifest_groups (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    repo_id UUID NOT NULL REFERENCES repositories(id) ON DELETE CASCADE,
    group_name VARCHAR(128) NOT NULL,
    group_type VARCHAR(64) NOT NULL,
    relative_path TEXT NOT NULL,
    inferred_environment VARCHAR(64),
    is_deployable BOOLEAN NOT NULL DEFAULT FALSE,
    resource_count INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX uq_repo_manifest_group_path ON repository_manifest_groups(repo_id, relative_path);
CREATE INDEX idx_repo_manifest_group_repo_id ON repository_manifest_groups(repo_id);
CREATE INDEX idx_repo_manifest_group_deployable ON repository_manifest_groups(repo_id, is_deployable);
