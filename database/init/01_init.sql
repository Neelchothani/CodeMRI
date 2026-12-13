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

-- Phase 2 Tables: Source Code Intelligence & Repository History Mining
CREATE TABLE IF NOT EXISTS analysis_runs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    repository_id UUID NOT NULL REFERENCES repositories (id) ON DELETE CASCADE,
    status VARCHAR(64) NOT NULL,
    parser_status VARCHAR(64) NOT NULL,
    mining_status VARCHAR(64) NOT NULL,
    dependency_status VARCHAR(64) NOT NULL DEFAULT 'NOT_IMPLEMENTED',
    architecture_status VARCHAR(64) NOT NULL DEFAULT 'NOT_IMPLEMENTED',
    history_depth_requested INTEGER,
    is_shallow_history BOOLEAN NOT NULL DEFAULT FALSE,
    history_note TEXT,
    total_files_scanned INTEGER NOT NULL DEFAULT 0,
    supported_files_parsed INTEGER NOT NULL DEFAULT 0,
    unsupported_files_count INTEGER NOT NULL DEFAULT 0,
    skipped_files_count INTEGER NOT NULL DEFAULT 0,
    syntax_error_files_count INTEGER NOT NULL DEFAULT 0,
    total_lines_of_code INTEGER NOT NULL DEFAULT 0,
    total_comment_lines INTEGER NOT NULL DEFAULT 0,
    total_classes INTEGER NOT NULL DEFAULT 0,
    total_functions INTEGER NOT NULL DEFAULT 0,
    total_imports INTEGER NOT NULL DEFAULT 0,
    total_exports INTEGER NOT NULL DEFAULT 0,
    total_commits_analysed INTEGER NOT NULL DEFAULT 0,
    unique_contributors_count INTEGER NOT NULL DEFAULT 0,
    total_co_change_pairs INTEGER NOT NULL DEFAULT 0,
    total_internal_dependencies INTEGER NOT NULL DEFAULT 0,
    total_external_dependencies INTEGER NOT NULL DEFAULT 0,
    total_unresolved_dependencies INTEGER NOT NULL DEFAULT 0,
    total_function_calls INTEGER NOT NULL DEFAULT 0,
    total_unresolved_calls INTEGER NOT NULL DEFAULT 0,
    total_components INTEGER NOT NULL DEFAULT 0,
    circular_dependency_count INTEGER NOT NULL DEFAULT 0,
    language_distribution_json TEXT,
    unsupported_languages_json TEXT,
    started_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMP WITH TIME ZONE,
    error_message TEXT
);

CREATE INDEX IF NOT EXISTS idx_analysis_runs_repo_started ON analysis_runs (repository_id, started_at DESC);

CREATE TABLE IF NOT EXISTS source_files (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    repository_id UUID NOT NULL REFERENCES repositories (id) ON DELETE CASCADE,
    analysis_run_id UUID NOT NULL REFERENCES analysis_runs (id) ON DELETE CASCADE,
    file_path VARCHAR(1024) NOT NULL,
    language VARCHAR(64) NOT NULL,
    line_count INTEGER NOT NULL DEFAULT 0,
    code_lines INTEGER NOT NULL DEFAULT 0,
    comment_lines INTEGER NOT NULL DEFAULT 0,
    function_count INTEGER NOT NULL DEFAULT 0,
    class_count INTEGER NOT NULL DEFAULT 0,
    import_count INTEGER NOT NULL DEFAULT 0,
    export_count INTEGER NOT NULL DEFAULT 0,
    has_syntax_errors BOOLEAN NOT NULL DEFAULT FALSE,
    parse_error_message TEXT,
    CONSTRAINT uq_source_files_run_path UNIQUE (analysis_run_id, file_path)
);

CREATE INDEX IF NOT EXISTS idx_source_files_repo_run ON source_files (repository_id, analysis_run_id);
CREATE INDEX IF NOT EXISTS idx_source_files_language ON source_files (analysis_run_id, language);

CREATE TABLE IF NOT EXISTS code_elements (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    repository_id UUID NOT NULL REFERENCES repositories (id) ON DELETE CASCADE,
    analysis_run_id UUID NOT NULL REFERENCES analysis_runs (id) ON DELETE CASCADE,
    source_file_id UUID NOT NULL REFERENCES source_files (id) ON DELETE CASCADE,
    element_key VARCHAR(512) NOT NULL,
    parent_element_id UUID REFERENCES code_elements (id) ON DELETE CASCADE,
    element_type VARCHAR(32) NOT NULL,
    name VARCHAR(256) NOT NULL,
    qualified_name VARCHAR(512) NOT NULL,
    start_line INTEGER NOT NULL,
    end_line INTEGER NOT NULL,
    is_exported BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_code_elements_file_key UNIQUE (source_file_id, element_key)
);

CREATE INDEX IF NOT EXISTS idx_code_elements_file ON code_elements (source_file_id, start_line);
CREATE INDEX IF NOT EXISTS idx_code_elements_run_type ON code_elements (analysis_run_id, element_type);

CREATE TABLE IF NOT EXISTS file_imports (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    repository_id UUID NOT NULL REFERENCES repositories (id) ON DELETE CASCADE,
    analysis_run_id UUID NOT NULL REFERENCES analysis_runs (id) ON DELETE CASCADE,
    source_file_id UUID NOT NULL REFERENCES source_files (id) ON DELETE CASCADE,
    source_module VARCHAR(512) NOT NULL,
    imported_symbols TEXT,
    import_kind VARCHAR(32) NOT NULL,
    raw_statement TEXT,
    line_number INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_file_imports_file ON file_imports (source_file_id, line_number);

CREATE TABLE IF NOT EXISTS file_exports (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    repository_id UUID NOT NULL REFERENCES repositories (id) ON DELETE CASCADE,
    analysis_run_id UUID NOT NULL REFERENCES analysis_runs (id) ON DELETE CASCADE,
    source_file_id UUID NOT NULL REFERENCES source_files (id) ON DELETE CASCADE,
    export_name VARCHAR(256) NOT NULL,
    export_kind VARCHAR(32) NOT NULL,
    source_module VARCHAR(512),
    line_number INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_file_exports_file ON file_exports (source_file_id, line_number);

CREATE TABLE IF NOT EXISTS contributors (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    repository_id UUID NOT NULL REFERENCES repositories (id) ON DELETE CASCADE,
    analysis_run_id UUID NOT NULL REFERENCES analysis_runs (id) ON DELETE CASCADE,
    name VARCHAR(256) NOT NULL,
    email VARCHAR(256) NOT NULL,
    commit_count INTEGER NOT NULL DEFAULT 0,
    total_insertions INTEGER NOT NULL DEFAULT 0,
    total_deletions INTEGER NOT NULL DEFAULT 0,
    first_commit_at TIMESTAMP WITH TIME ZONE,
    last_commit_at TIMESTAMP WITH TIME ZONE,
    CONSTRAINT uq_contributors_repo_email UNIQUE (repository_id, email)
);

CREATE INDEX IF NOT EXISTS idx_contributors_repo_commits ON contributors (repository_id, commit_count DESC);

CREATE TABLE IF NOT EXISTS commits (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    repository_id UUID NOT NULL REFERENCES repositories (id) ON DELETE CASCADE,
    analysis_run_id UUID NOT NULL REFERENCES analysis_runs (id) ON DELETE CASCADE,
    contributor_id UUID REFERENCES contributors (id) ON DELETE SET NULL,
    commit_sha VARCHAR(64) NOT NULL,
    message TEXT,
    author_name VARCHAR(256) NOT NULL,
    author_email VARCHAR(256) NOT NULL,
    committed_at TIMESTAMP WITH TIME ZONE NOT NULL,
    files_changed_count INTEGER NOT NULL DEFAULT 0,
    total_insertions INTEGER NOT NULL DEFAULT 0,
    total_deletions INTEGER NOT NULL DEFAULT 0,
    CONSTRAINT uq_commits_repo_sha UNIQUE (repository_id, commit_sha)
);

CREATE INDEX IF NOT EXISTS idx_commits_repo_time ON commits (repository_id, committed_at DESC);

CREATE TABLE IF NOT EXISTS commit_files (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    repository_id UUID NOT NULL REFERENCES repositories (id) ON DELETE CASCADE,
    commit_id UUID NOT NULL REFERENCES commits (id) ON DELETE CASCADE,
    file_path VARCHAR(1024) NOT NULL,
    insertions INTEGER NOT NULL DEFAULT 0,
    deletions INTEGER NOT NULL DEFAULT 0,
    CONSTRAINT uq_commit_files_commit_path UNIQUE (commit_id, file_path)
);

CREATE INDEX IF NOT EXISTS idx_commit_files_repo_path ON commit_files (repository_id, file_path);

CREATE TABLE IF NOT EXISTS co_change_relationships (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    repository_id UUID NOT NULL REFERENCES repositories (id) ON DELETE CASCADE,
    analysis_run_id UUID NOT NULL REFERENCES analysis_runs (id) ON DELETE CASCADE,
    file_a VARCHAR(1024) NOT NULL,
    file_b VARCHAR(1024) NOT NULL,
    co_change_count INTEGER NOT NULL DEFAULT 0,
    first_seen_at TIMESTAMP WITH TIME ZONE,
    last_seen_at TIMESTAMP WITH TIME ZONE,
    CONSTRAINT uq_co_change_run_pair UNIQUE (analysis_run_id, file_a, file_b)
);

CREATE INDEX IF NOT EXISTS idx_co_change_run_count ON co_change_relationships (analysis_run_id, co_change_count DESC);

-- Phase 3 Tables: Dependency Intelligence & Architecture Recovery
CREATE TABLE IF NOT EXISTS dependency_edges (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    repository_id UUID NOT NULL REFERENCES repositories (id) ON DELETE CASCADE,
    analysis_run_id UUID NOT NULL REFERENCES analysis_runs (id) ON DELETE CASCADE,
    source_file_id UUID NOT NULL REFERENCES source_files (id) ON DELETE CASCADE,
    source_file_path VARCHAR(1024) NOT NULL,
    target_file_id UUID REFERENCES source_files (id) ON DELETE SET NULL,
    target_identifier VARCHAR(1024) NOT NULL,
    imported_symbol VARCHAR(512) NOT NULL DEFAULT '',
    raw_statement TEXT,
    language VARCHAR(64) NOT NULL,
    dependency_type VARCHAR(32) NOT NULL,
    resolution_status VARCHAR(32) NOT NULL,
    confidence DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    evidence TEXT,
    line_number INTEGER NOT NULL DEFAULT 0,
    CONSTRAINT uq_dep_edges_run_unique UNIQUE (
        analysis_run_id,
        source_file_path,
        target_identifier,
        imported_symbol,
        dependency_type,
        resolution_status
    )
);

CREATE INDEX IF NOT EXISTS idx_dep_edges_repo_run ON dependency_edges (repository_id, analysis_run_id);
CREATE INDEX IF NOT EXISTS idx_dep_edges_source ON dependency_edges (analysis_run_id, source_file_id);
CREATE INDEX IF NOT EXISTS idx_dep_edges_target ON dependency_edges (analysis_run_id, target_file_id);
CREATE INDEX IF NOT EXISTS idx_dep_edges_status ON dependency_edges (analysis_run_id, resolution_status);

CREATE TABLE IF NOT EXISTS unresolved_dependencies (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    repository_id UUID NOT NULL REFERENCES repositories (id) ON DELETE CASCADE,
    analysis_run_id UUID NOT NULL REFERENCES analysis_runs (id) ON DELETE CASCADE,
    source_file_id UUID NOT NULL REFERENCES source_files (id) ON DELETE CASCADE,
    source_file_path VARCHAR(1024) NOT NULL,
    source_module VARCHAR(512) NOT NULL,
    imported_symbol VARCHAR(512) NOT NULL DEFAULT '',
    raw_statement TEXT,
    language VARCHAR(64) NOT NULL,
    dependency_type VARCHAR(32) NOT NULL,
    reason TEXT,
    line_number INTEGER NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_unresolved_deps_run ON unresolved_dependencies (repository_id, analysis_run_id);
CREATE INDEX IF NOT EXISTS idx_unresolved_deps_file ON unresolved_dependencies (source_file_id);

CREATE TABLE IF NOT EXISTS function_call_edges (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    repository_id UUID NOT NULL REFERENCES repositories (id) ON DELETE CASCADE,
    analysis_run_id UUID NOT NULL REFERENCES analysis_runs (id) ON DELETE CASCADE,
    caller_file_id UUID NOT NULL REFERENCES source_files (id) ON DELETE CASCADE,
    caller_file_path VARCHAR(1024) NOT NULL,
    caller_function VARCHAR(512) NOT NULL,
    callee_file_id UUID REFERENCES source_files (id) ON DELETE SET NULL,
    callee_file_path VARCHAR(1024),
    callee_function VARCHAR(512) NOT NULL,
    call_type VARCHAR(32) NOT NULL,
    resolution_status VARCHAR(32) NOT NULL,
    confidence DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    evidence TEXT,
    line_number INTEGER NOT NULL DEFAULT 0,
    call_count INTEGER NOT NULL DEFAULT 1,
    CONSTRAINT uq_fn_call_edges_run_unique UNIQUE (
        analysis_run_id,
        caller_file_path,
        caller_function,
        callee_function,
        call_type,
        resolution_status
    )
);

CREATE INDEX IF NOT EXISTS idx_fn_calls_repo_run ON function_call_edges (repository_id, analysis_run_id);
CREATE INDEX IF NOT EXISTS idx_fn_calls_caller ON function_call_edges (analysis_run_id, caller_file_id);
CREATE INDEX IF NOT EXISTS idx_fn_calls_callee ON function_call_edges (analysis_run_id, callee_file_id);

CREATE TABLE IF NOT EXISTS unresolved_function_calls (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    repository_id UUID NOT NULL REFERENCES repositories (id) ON DELETE CASCADE,
    analysis_run_id UUID NOT NULL REFERENCES analysis_runs (id) ON DELETE CASCADE,
    caller_file_id UUID NOT NULL REFERENCES source_files (id) ON DELETE CASCADE,
    caller_file_path VARCHAR(1024) NOT NULL,
    caller_function VARCHAR(512) NOT NULL,
    callee_expression VARCHAR(512) NOT NULL,
    call_type VARCHAR(32) NOT NULL,
    reason TEXT,
    line_number INTEGER NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_unresolved_calls_run ON unresolved_function_calls (repository_id, analysis_run_id);
CREATE INDEX IF NOT EXISTS idx_unresolved_calls_file ON unresolved_function_calls (caller_file_id);

CREATE TABLE IF NOT EXISTS architecture_components (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    repository_id UUID NOT NULL REFERENCES repositories (id) ON DELETE CASCADE,
    analysis_run_id UUID NOT NULL REFERENCES analysis_runs (id) ON DELETE CASCADE,
    component_name VARCHAR(256) NOT NULL,
    component_type VARCHAR(64) NOT NULL,
    confidence DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    evidence_json TEXT,
    modules_json TEXT,
    file_count INTEGER NOT NULL DEFAULT 0,
    fan_in INTEGER NOT NULL DEFAULT 0,
    fan_out INTEGER NOT NULL DEFAULT 0,
    internal_dependency_count INTEGER NOT NULL DEFAULT 0,
    external_dependency_count INTEGER NOT NULL DEFAULT 0,
    unresolved_dependency_count INTEGER NOT NULL DEFAULT 0,
    coupling_between_components INTEGER NOT NULL DEFAULT 0,
    structural_centrality DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    is_circular BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_arch_comp_run_name UNIQUE (analysis_run_id, component_name)
);

CREATE INDEX IF NOT EXISTS idx_arch_comp_repo_run ON architecture_components (repository_id, analysis_run_id);

CREATE TABLE IF NOT EXISTS component_file_mappings (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    repository_id UUID NOT NULL REFERENCES repositories (id) ON DELETE CASCADE,
    analysis_run_id UUID NOT NULL REFERENCES analysis_runs (id) ON DELETE CASCADE,
    component_id UUID NOT NULL REFERENCES architecture_components (id) ON DELETE CASCADE,
    source_file_id UUID NOT NULL REFERENCES source_files (id) ON DELETE CASCADE,
    file_path VARCHAR(1024) NOT NULL,
    module_name VARCHAR(256) NOT NULL,
    CONSTRAINT uq_comp_file_run_path UNIQUE (analysis_run_id, file_path)
);

CREATE INDEX IF NOT EXISTS idx_comp_file_comp ON component_file_mappings (component_id);
CREATE INDEX IF NOT EXISTS idx_comp_file_source ON component_file_mappings (source_file_id);

CREATE TABLE IF NOT EXISTS dependency_metrics (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    repository_id UUID NOT NULL REFERENCES repositories (id) ON DELETE CASCADE,
    analysis_run_id UUID NOT NULL REFERENCES analysis_runs (id) ON DELETE CASCADE,
    source_file_id UUID NOT NULL REFERENCES source_files (id) ON DELETE CASCADE,
    file_path VARCHAR(1024) NOT NULL,
    language VARCHAR(64) NOT NULL,
    in_degree INTEGER NOT NULL DEFAULT 0,
    out_degree INTEGER NOT NULL DEFAULT 0,
    fan_in INTEGER NOT NULL DEFAULT 0,
    fan_out INTEGER NOT NULL DEFAULT 0,
    internal_dependency_count INTEGER NOT NULL DEFAULT 0,
    external_dependency_count INTEGER NOT NULL DEFAULT 0,
    unresolved_dependency_count INTEGER NOT NULL DEFAULT 0,
    dependency_depth INTEGER NOT NULL DEFAULT 0,
    dependency_concentration DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    structural_centrality DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    scc_id INTEGER NOT NULL DEFAULT 0,
    is_circular BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_dep_metrics_run_path UNIQUE (analysis_run_id, file_path)
);

CREATE INDEX IF NOT EXISTS idx_dep_metrics_repo_run ON dependency_metrics (repository_id, analysis_run_id);
CREATE INDEX IF NOT EXISTS idx_dep_metrics_file ON dependency_metrics (source_file_id);
