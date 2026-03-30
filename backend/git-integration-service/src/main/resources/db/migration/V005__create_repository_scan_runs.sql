CREATE TABLE repository_scan_runs (
    id UUID PRIMARY KEY,
    repo_id UUID NULL REFERENCES repositories(id) ON DELETE SET NULL,
    org_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    job_type VARCHAR(50) NOT NULL,
    status VARCHAR(50) NOT NULL,
    started_at TIMESTAMP WITH TIME ZONE,
    completed_at TIMESTAMP WITH TIME ZONE,
    error_message TEXT
);

CREATE INDEX idx_repository_scan_runs_org_id ON repository_scan_runs(org_id);
CREATE INDEX idx_repository_scan_runs_repo_id ON repository_scan_runs(repo_id);
CREATE INDEX idx_repository_scan_runs_status ON repository_scan_runs(status);
