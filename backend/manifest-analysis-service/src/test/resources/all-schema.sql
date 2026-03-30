-- src/test/resources/db/migration/V002__create_organizations.sql
CREATE TABLE organizations (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    github_org_name VARCHAR(255) NOT NULL,
    status VARCHAR(50) NOT NULL,
    include_archived_repos BOOLEAN NOT NULL DEFAULT FALSE,
    include_forks BOOLEAN NOT NULL DEFAULT FALSE,
    default_branch_only BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_organizations_github_org_name ON organizations(github_org_name);

-- src/test/resources/db/migration/V003__create_org_credentials.sql
CREATE TABLE org_credentials (
    id UUID PRIMARY KEY,
    org_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    credential_mode VARCHAR(50) NOT NULL,
    encrypted_pat TEXT,
    gcp_project_id VARCHAR(255),
    secret_name VARCHAR(255),
    secret_version VARCHAR(255),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE UNIQUE INDEX idx_org_credentials_org_id ON org_credentials(org_id);

-- src/test/resources/db/migration/V004__create_repositories.sql
CREATE TABLE repositories (
    id UUID PRIMARY KEY,
    org_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    github_repo_id BIGINT NOT NULL,
    name VARCHAR(255) NOT NULL,
    full_name VARCHAR(500) NOT NULL,
    default_branch VARCHAR(255),
    visibility VARCHAR(50) NOT NULL,
    archived BOOLEAN NOT NULL DEFAULT FALSE,
    fork BOOLEAN NOT NULL DEFAULT FALSE,
    repo_url TEXT NOT NULL,
    scan_status VARCHAR(50) NOT NULL,
    last_scan_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uq_repositories_org_github UNIQUE (org_id, github_repo_id)
);

CREATE INDEX idx_repositories_org_id ON repositories(org_id);
CREATE INDEX idx_repositories_scan_status ON repositories(scan_status);
-- H2 does not support expression indexes like PostgreSQL LOWER(name); column index is enough for tests.
CREATE INDEX idx_repositories_name_lower ON repositories (name);

-- src/test/resources/db/migration/V005__create_repository_scan_runs.sql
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

-- src/test/resources/db/migration/V006__create_repository_files.sql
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

-- src/test/resources/db/migration/V007__create_repository_tech_stack.sql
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

-- src/test/resources/db/migration/V008__create_repository_k8s_resources.sql
CREATE TABLE repository_k8s_resources (
    id UUID PRIMARY KEY,
    repo_id UUID NOT NULL REFERENCES repositories(id) ON DELETE CASCADE,
    source_file_path TEXT NOT NULL,
    resource_kind VARCHAR(100) NOT NULL,
    resource_name VARCHAR(500) NOT NULL,
    namespace VARCHAR(500),
    api_version VARCHAR(200) NOT NULL,
    labels_json JSON,
    annotations_json JSON,
    spec_json JSON,
    image_refs_json JSON,
    ports_json JSON,
    selectors_json JSON,
    env_refs_json JSON,
    volume_refs_json JSON,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_repository_k8s_resources_repo_id ON repository_k8s_resources(repo_id);
CREATE INDEX idx_repository_k8s_resources_repo_kind ON repository_k8s_resources(repo_id, resource_kind);

CREATE TABLE repository_k8s_analysis (
    repo_id UUID PRIMARY KEY REFERENCES repositories(id) ON DELETE CASCADE,
    warnings_json JSON NOT NULL,
    summary_json JSON NOT NULL,
    document_count INT NOT NULL DEFAULT 0,
    resource_count INT NOT NULL DEFAULT 0,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE TABLE repository_deployability (
    id UUID PRIMARY KEY,
    repo_id UUID NOT NULL UNIQUE REFERENCES repositories(id) ON DELETE CASCADE,
    is_deployable BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(32) NOT NULL,
    score INT NOT NULL DEFAULT 0,
    reasons_json JSON NOT NULL,
    warnings_json JSON NOT NULL,
    remediation_json JSON NOT NULL,
    last_evaluated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_repository_deployability_repo_id ON repository_deployability(repo_id);

