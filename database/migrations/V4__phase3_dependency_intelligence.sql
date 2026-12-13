-- Phase 3: Dependency Intelligence & Architecture Recovery Migration
-- Safe, idempotent migration preserving all Phase 1 and Phase 2 data.

-- Extend analysis_runs with Phase 3 stage statuses and summary counts
ALTER TABLE analysis_runs ADD COLUMN IF NOT EXISTS dependency_status VARCHAR(64) NOT NULL DEFAULT 'NOT_IMPLEMENTED';
ALTER TABLE analysis_runs ADD COLUMN IF NOT EXISTS architecture_status VARCHAR(64) NOT NULL DEFAULT 'NOT_IMPLEMENTED';
ALTER TABLE analysis_runs ADD COLUMN IF NOT EXISTS total_internal_dependencies INTEGER NOT NULL DEFAULT 0;
ALTER TABLE analysis_runs ADD COLUMN IF NOT EXISTS total_external_dependencies INTEGER NOT NULL DEFAULT 0;
ALTER TABLE analysis_runs ADD COLUMN IF NOT EXISTS total_unresolved_dependencies INTEGER NOT NULL DEFAULT 0;
ALTER TABLE analysis_runs ADD COLUMN IF NOT EXISTS total_function_calls INTEGER NOT NULL DEFAULT 0;
ALTER TABLE analysis_runs ADD COLUMN IF NOT EXISTS total_unresolved_calls INTEGER NOT NULL DEFAULT 0;
ALTER TABLE analysis_runs ADD COLUMN IF NOT EXISTS total_components INTEGER NOT NULL DEFAULT 0;
ALTER TABLE analysis_runs ADD COLUMN IF NOT EXISTS circular_dependency_count INTEGER NOT NULL DEFAULT 0;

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
