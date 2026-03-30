-- ============================================================================
-- V001: Create users, roles, and user_roles tables with seed data
-- ============================================================================

CREATE TABLE roles (
    id          BIGSERIAL       PRIMARY KEY,
    name        VARCHAR(50)     NOT NULL UNIQUE,
    description VARCHAR(255),
    created_at  TIMESTAMPTZ     NOT NULL DEFAULT NOW()
);

CREATE TABLE users (
    id              UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    email           VARCHAR(255)    NOT NULL UNIQUE,
    password_hash   VARCHAR(255)    NOT NULL,
    full_name       VARCHAR(255)    NOT NULL,
    enabled         BOOLEAN         NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ     NOT NULL DEFAULT NOW()
);

CREATE TABLE user_roles (
    user_id     UUID        NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id     BIGINT      NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, role_id)
);

CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_user_roles_user_id ON user_roles(user_id);
CREATE INDEX idx_user_roles_role_id ON user_roles(role_id);

-- ============================================================================
-- Seed roles
-- ============================================================================
INSERT INTO roles (name, description) VALUES
    ('PLATFORM_ADMIN',  'Full platform administrator'),
    ('DEVOPS_ENGINEER', 'DevOps engineer with deployment access'),
    ('DEVELOPER',       'Developer with pipeline management access'),
    ('VIEWER',          'Read-only viewer');

-- ============================================================================
-- Seed users  (default password for all: Changeme1!)
-- BCrypt hash generated with cost factor 10
-- ============================================================================
INSERT INTO users (id, email, password_hash, full_name) VALUES
    ('a0000000-0000-0000-0000-000000000001', 'admin@example.com',
     '$2a$10$KTlpv6x9fPWNYcwaupYZzuUVh9OsF9g7WItQldIEs5YVGVtdeGD.2',
     'Platform Admin'),
    ('a0000000-0000-0000-0000-000000000002', 'devops@example.com',
     '$2a$10$KTlpv6x9fPWNYcwaupYZzuUVh9OsF9g7WItQldIEs5YVGVtdeGD.2',
     'DevOps Engineer'),
    ('a0000000-0000-0000-0000-000000000003', 'developer@example.com',
     '$2a$10$KTlpv6x9fPWNYcwaupYZzuUVh9OsF9g7WItQldIEs5YVGVtdeGD.2',
     'Jane Developer'),
    ('a0000000-0000-0000-0000-000000000004', 'viewer@example.com',
     '$2a$10$KTlpv6x9fPWNYcwaupYZzuUVh9OsF9g7WItQldIEs5YVGVtdeGD.2',
     'View Only');

-- ============================================================================
-- Assign roles
-- ============================================================================
INSERT INTO user_roles (user_id, role_id) VALUES
    ('a0000000-0000-0000-0000-000000000001', (SELECT id FROM roles WHERE name = 'PLATFORM_ADMIN')),
    ('a0000000-0000-0000-0000-000000000002', (SELECT id FROM roles WHERE name = 'DEVOPS_ENGINEER')),
    ('a0000000-0000-0000-0000-000000000003', (SELECT id FROM roles WHERE name = 'DEVELOPER')),
    ('a0000000-0000-0000-0000-000000000004', (SELECT id FROM roles WHERE name = 'VIEWER'));
