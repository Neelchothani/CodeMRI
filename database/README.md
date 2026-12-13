# CodeMRI Database Layer

This directory contains database initialization scripts, incremental SQL migrations, and schema documentation for PostgreSQL.

## Structure

- `init/01_init.sql` — Full schema bootstrap mounted into PostgreSQL via Docker Compose (`/docker-entrypoint-initdb.d`).
- `migrations/V2__phase1_github_metadata_and_ingestion.sql` — Idempotent Phase 1 migration adding GitHub metadata and ingestion columns.
- `migrations/V3__phase2_code_intelligence_and_mining.sql` — Idempotent Phase 2 migration creating tables for `analysis_runs`, `source_files`, `code_elements`, `file_imports`, `file_exports`, `contributors`, `commits`, `commit_files`, and `co_change_relationships`.

## Core Tables

- `repositories` — Registered GitHub repositories, metadata, and latest ingestion state.
- `analysis_runs` — Tracks each Phase 2+ analysis execution (`parser_status`, `mining_status`, counts, language distribution).
- `source_files` — Parsed source files with language, line metrics, syntax-error flags, and counts (`UNIQUE(analysis_run_id, file_path)`).
- `code_elements` — Extracted classes, interfaces, enums, methods, and functions with start/end lines and self-referential `parent_element_id`.
- `file_imports` / `file_exports` — Extracted import/export statements with line numbers.
- `contributors` — Deduplicated repository contributors (`UNIQUE(repository_id, email)`).
- `commits` / `commit_files` — Deduplicated commit history (`UNIQUE(repository_id, commit_sha)`) and per-file insertion/deletion stats.
- `co_change_relationships` — Historical co-change pairs (`UNIQUE(analysis_run_id, file_a, file_b)`), kept separate from source dependencies.
