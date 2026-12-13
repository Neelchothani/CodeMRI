# CodeMRI Database Layer

This directory contains database initialization scripts, incremental SQL migrations, and schema documentation for PostgreSQL.

## Structure

- `init/01_init.sql` — Initial schema bootstrap mounted into PostgreSQL via Docker Compose (`/docker-entrypoint-initdb.d`).
- `migrations/V2__phase1_github_metadata_and_ingestion.sql` — Idempotent Phase 1 migration adding GitHub repository metadata and ingestion tracking columns without dropping existing data.

## Core Tables (Phase 1)

- `repositories`
  - Identity & lifecycle: `id`, `repository_url`, `owner`, `name`, `status`, `analysis_engine_status`, `analysis_message`, `created_at`, `updated_at`
  - GitHub metadata: `description`, `default_branch`, `primary_language`, `stars_count`, `forks_count`, `open_issues_count`, `repo_size_kb`, `repo_created_at`, `repo_updated_at`
  - Ingestion state: `ingestion_status`, `workspace_reference`, `cloned_commit_sha`, `ingested_file_count`, `ingestion_started_at`, `ingestion_completed_at`, `error_message`
