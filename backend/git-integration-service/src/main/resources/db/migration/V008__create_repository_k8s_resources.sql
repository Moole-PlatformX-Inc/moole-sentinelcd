CREATE TABLE repository_k8s_resources (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    repo_id UUID NOT NULL REFERENCES repositories(id) ON DELETE CASCADE,
    source_file_path TEXT NOT NULL,
    resource_kind VARCHAR(100) NOT NULL,
    resource_name VARCHAR(500) NOT NULL,
    namespace VARCHAR(500),
    api_version VARCHAR(200) NOT NULL,
    labels_json JSONB,
    annotations_json JSONB,
    spec_json JSONB,
    image_refs_json JSONB,
    ports_json JSONB,
    selectors_json JSONB,
    env_refs_json JSONB,
    volume_refs_json JSONB,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_repository_k8s_resources_repo_id ON repository_k8s_resources(repo_id);
CREATE INDEX idx_repository_k8s_resources_repo_kind ON repository_k8s_resources(repo_id, resource_kind);

CREATE TABLE repository_k8s_analysis (
    repo_id UUID PRIMARY KEY REFERENCES repositories(id) ON DELETE CASCADE,
    warnings_json JSONB NOT NULL DEFAULT '[]'::jsonb,
    summary_json JSONB NOT NULL DEFAULT '{}'::jsonb,
    document_count INT NOT NULL DEFAULT 0,
    resource_count INT NOT NULL DEFAULT 0,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);
