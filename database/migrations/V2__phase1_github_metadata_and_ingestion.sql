-- Phase 1: GitHub Repository Metadata and Ingestion State Migration
-- Safe, idempotent migration for existing Phase 0 PostgreSQL databases.

ALTER TABLE repositories ADD COLUMN IF NOT EXISTS description TEXT;
ALTER TABLE repositories ADD COLUMN IF NOT EXISTS default_branch VARCHAR(128);
ALTER TABLE repositories ADD COLUMN IF NOT EXISTS primary_language VARCHAR(128);
ALTER TABLE repositories ADD COLUMN IF NOT EXISTS stars_count INTEGER;
ALTER TABLE repositories ADD COLUMN IF NOT EXISTS forks_count INTEGER;
ALTER TABLE repositories ADD COLUMN IF NOT EXISTS open_issues_count INTEGER;
ALTER TABLE repositories ADD COLUMN IF NOT EXISTS repo_size_kb BIGINT;
ALTER TABLE repositories ADD COLUMN IF NOT EXISTS repo_created_at TIMESTAMP WITH TIME ZONE;
ALTER TABLE repositories ADD COLUMN IF NOT EXISTS repo_updated_at TIMESTAMP WITH TIME ZONE;
ALTER TABLE repositories ADD COLUMN IF NOT EXISTS ingestion_status VARCHAR(64);
ALTER TABLE repositories ADD COLUMN IF NOT EXISTS workspace_reference VARCHAR(256);
ALTER TABLE repositories ADD COLUMN IF NOT EXISTS cloned_commit_sha VARCHAR(64);
ALTER TABLE repositories ADD COLUMN IF NOT EXISTS ingested_file_count INTEGER;
ALTER TABLE repositories ADD COLUMN IF NOT EXISTS ingestion_started_at TIMESTAMP WITH TIME ZONE;
ALTER TABLE repositories ADD COLUMN IF NOT EXISTS ingestion_completed_at TIMESTAMP WITH TIME ZONE;
ALTER TABLE repositories ADD COLUMN IF NOT EXISTS error_message TEXT;

CREATE INDEX IF NOT EXISTS idx_repositories_ingestion_status ON repositories (ingestion_status);
