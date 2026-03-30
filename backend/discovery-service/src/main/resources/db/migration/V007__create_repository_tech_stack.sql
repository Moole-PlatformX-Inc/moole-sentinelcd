CREATE TABLE repository_tech_stack (
    id UUID PRIMARY KEY,
    repo_id UUID NOT NULL REFERENCES repositories(id) ON DELETE CASCADE,
    category VARCHAR(64) NOT NULL,
    name VARCHAR(128) NOT NULL,
    version_hint VARCHAR(256),
    confidence_score NUMERIC(5,4) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_repository_tech_stack_repo_id ON repository_tech_stack(repo_id);

ALTER TABLE repositories ADD COLUMN primary_language VARCHAR(64);
ALTER TABLE repositories ADD COLUMN framework VARCHAR(128);
ALTER TABLE repositories ADD COLUMN has_dockerfile BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE repositories ADD COLUMN has_k8s_manifest BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE repositories ADD COLUMN has_helm_chart BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE repositories ADD COLUMN has_kustomize BOOLEAN NOT NULL DEFAULT FALSE;
