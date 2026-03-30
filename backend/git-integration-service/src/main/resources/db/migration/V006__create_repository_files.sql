CREATE TABLE repository_files (
    id UUID PRIMARY KEY,
    repo_id UUID NOT NULL REFERENCES repositories(id) ON DELETE CASCADE,
    path TEXT NOT NULL,
    file_type VARCHAR(64) NOT NULL,
    detected_kind VARCHAR(128),
    sha VARCHAR(64),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uq_repository_files_repo_path UNIQUE (repo_id, path)
);

CREATE INDEX idx_repository_files_repo_id ON repository_files(repo_id);
