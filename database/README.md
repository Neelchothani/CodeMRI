# CodeMRI Database Layer

This directory contains database initialization scripts and schema documentation for PostgreSQL.

## Structure

- `init/01_init.sql` — Initial schema bootstrap mounted into PostgreSQL via Docker Compose (`/docker-entrypoint-initdb.d`).

## Core Tables (Phase 0 Foundation)

- `repositories`
  - `id` (`UUID`, primary key)
  - `repository_url` (`VARCHAR(512)`, unique)
  - `owner` (`VARCHAR(128)`)
  - `name` (`VARCHAR(128)`)
  - `status` (`VARCHAR(64)`)
  - `analysis_engine_status` (`VARCHAR(64)`)
  - `analysis_message` (`TEXT`)
  - `created_at` (`TIMESTAMP WITH TIME ZONE`)
  - `updated_at` (`TIMESTAMP WITH TIME ZONE`)

## Future Phases

In Phase 1 and beyond, Flyway or Liquibase migrations will manage tables for:
- Parsed AST symbols, files, and modules
- Dependency graphs and co-change matrices
- Commit history, contributor activity, and issue links
- Technical debt snapshots and change-impact predictions
