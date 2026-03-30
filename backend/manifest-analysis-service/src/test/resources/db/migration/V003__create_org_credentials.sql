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
