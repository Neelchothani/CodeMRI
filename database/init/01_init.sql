-- CodeMRI Initial Database Bootstrap
-- Executed automatically by PostgreSQL Docker entrypoint on first initialization.

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- Base repositories table aligned with Spring Boot RepositoryEntity
CREATE TABLE IF NOT EXISTS repositories (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    repository_url VARCHAR(512) NOT NULL UNIQUE,
    owner VARCHAR(128) NOT NULL,
    name VARCHAR(128) NOT NULL,
    status VARCHAR(64) NOT NULL,
    analysis_engine_status VARCHAR(64),
    analysis_message TEXT,
    description TEXT,
    default_branch VARCHAR(128),
    primary_language VARCHAR(128),
    stars_count INTEGER,
    forks_count INTEGER,
    open_issues_count INTEGER,
    repo_size_kb BIGINT,
    repo_created_at TIMESTAMP WITH TIME ZONE,
    repo_updated_at TIMESTAMP WITH TIME ZONE,
    ingestion_status VARCHAR(64),
    workspace_reference VARCHAR(256),
    cloned_commit_sha VARCHAR(64),
    ingested_file_count INTEGER,
    ingestion_started_at TIMESTAMP WITH TIME ZONE,
    ingestion_completed_at TIMESTAMP WITH TIME ZONE,
    error_message TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_repositories_status ON repositories (status);
CREATE INDEX IF NOT EXISTS idx_repositories_ingestion_status ON repositories (ingestion_status);
CREATE INDEX IF NOT EXISTS idx_repositories_owner_name ON repositories (owner, name);
