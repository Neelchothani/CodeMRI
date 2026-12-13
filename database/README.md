# CodeMRI Database Layer

This directory contains database initialization scripts, incremental SQL migrations, and schema documentation for PostgreSQL.

## Structure

- `init/01_init.sql` — Full schema bootstrap mounted into PostgreSQL via Docker Compose (`/docker-entrypoint-initdb.d`).
- `migrations/V2__phase1_github_metadata_and_ingestion.sql` — Idempotent Phase 1 migration adding GitHub metadata and ingestion columns.
- `migrations/V3__phase2_code_intelligence_and_mining.sql` — Idempotent Phase 2 migration creating tables for `analysis_runs`, `source_files`, `code_elements`, `file_imports`, `file_exports`, `contributors`, `commits`, `commit_files`, and `co_change_relationships`.
- `migrations/V4__phase3_dependency_intelligence.sql` — Idempotent Phase 3 migration extending `analysis_runs` and adding `dependency_edges`, `unresolved_dependencies`, `function_call_edges`, `unresolved_function_calls`, `architecture_components`, `component_file_mappings`, and `dependency_metrics`.

## Core Tables

- `repositories` — Registered GitHub repositories, metadata, and latest ingestion state.
- `analysis_runs` — Tracks each analysis execution (`parser_status`, `mining_status`, `dependency_status`, `architecture_status`, summary counts).
- `source_files`, `code_elements`, `file_imports`, `file_exports` — Tree-sitter AST intelligence (`UNIQUE(analysis_run_id, file_path)`).
- `contributors`, `commits`, `commit_files` — Deduplicated Git history (`UNIQUE(repository_id, email)`, `UNIQUE(repository_id, commit_sha)`).
- `co_change_relationships` — Historical co-change pairs (`UNIQUE(analysis_run_id, file_a, file_b)`), kept separate from structural dependencies.
- `dependency_edges`, `unresolved_dependencies` — Cross-file import resolution edges (`INTERNAL`, `EXTERNAL`, `UNRESOLVED`) with confidence and evidence.
- `function_call_edges`, `unresolved_function_calls` — Intra-file and cross-file function/method/constructor calls (`RESOLVED_SAME_FILE`, `RESOLVED_CROSS_FILE`, `EXTERNAL`, `UNRESOLVED`).
- `architecture_components`, `component_file_mappings` — Evidence-based inferred components (`Presentation`, `Controller`, `Service`, `Data access`, `Model`, `Utility`, `Configuration`, `Infrastructure`, `Testing`, `Unknown / Unclassified`).
- `dependency_metrics` — Per-file structural metrics (`in_degree`, `out_degree`, `fan_in`, `fan_out`, `dependency_depth`, `dependency_concentration`, `structural_centrality`, `scc_id`, `is_circular`).
