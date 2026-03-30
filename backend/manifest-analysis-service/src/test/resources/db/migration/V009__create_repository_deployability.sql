CREATE TABLE repository_deployability (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    repo_id UUID NOT NULL UNIQUE REFERENCES repositories(id) ON DELETE CASCADE,
    is_deployable BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(32) NOT NULL,
    score INT NOT NULL DEFAULT 0,
    reasons_json JSONB NOT NULL DEFAULT '[]'::jsonb,
    warnings_json JSONB NOT NULL DEFAULT '[]'::jsonb,
    remediation_json JSONB NOT NULL DEFAULT '[]'::jsonb,
    last_evaluated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_repository_deployability_repo_id ON repository_deployability(repo_id);
CREATE INDEX idx_repository_deployability_status ON repository_deployability(status);
