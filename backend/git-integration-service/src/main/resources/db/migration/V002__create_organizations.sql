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
