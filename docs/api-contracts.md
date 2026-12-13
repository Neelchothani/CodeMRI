# CodeMRI API Contracts (Phase 3)

## 1. Spring Boot Backend (`http://localhost:8080/api`)

### Core & Phase 1/2 Endpoints

- `GET /api/health` — Backend, database, and analysis-engine reachability.
- `POST /api/repositories` — Validate public GitHub URL, fetch GitHub REST metadata, persist repository, trigger Phase 3 pipeline on FastAPI, and persist parsed files, Git history, dependencies, calls, components, and metrics. Request: `{ "repositoryUrl": "https://github.com/pallets/flask", "historyDepth": 100, "fullHistory": false }`.
- `POST /api/repositories/{id}/analyze` — Re-run analysis with optional `{ "historyDepth": 200, "fullHistory": false }`, creating a new isolated `analysis_runs` record.
- `GET /api/repositories`, `GET /api/repositories/{id}`, `GET /api/repositories/{id}/details` — Repository records, GitHub metadata, ingestion telemetry, and module readiness.
- `GET /api/repositories/{id}/analysis-status` — Latest `AnalysisRun` statuses (`parserStatus`, `miningStatus`, `dependencyStatus`, `architectureStatus`, history scope).
- `GET /api/repositories/{id}/summary` — Language distribution, LOC, classes, functions, imports, exports, commits, contributors, and co-change pair count.
- `GET /api/repositories/{id}/files?language=&search=` — Parsed source files for the latest analysis run.
- `GET /api/repositories/{id}/files/{fileId}` — AST elements (`startLine`, `endLine`, `parentElementId`), imports, and exports.
- `GET /api/repositories/{id}/commits?limit=50`, `GET /api/repositories/{id}/contributors`, `GET /api/repositories/{id}/co-changes?limit=50` — Mined Git evolution & historical co-change pairs.

---

### Phase 3 Endpoints (Dependency Intelligence & Architecture Recovery)

All Phase 3 endpoints scope results to the repository's latest `AnalysisRun` and return `404` when `{id}` does not exist. Repository-relative file paths are exposed; local OS workspace paths are never exposed.

#### `GET /api/repositories/{id}/architecture`
Returns recovered `ArchitectureOverviewResponse`: component counts, module counts, internal/external/unresolved counts, circular dependency count, `classificationCounts`, `circularComponentGroups`, and component summaries with `supportingEvidence` and `confidence`.

#### `GET /api/repositories/{id}/components`
Lists recovered architectural components ordered by `fileCount` descending, `componentName` ascending.

#### `GET /api/repositories/{id}/components/{componentId}`
Returns full `ArchitectureComponentDetailResponse` for a component: `componentType`, `confidence`, `supportingEvidence`, `modules` (grouped module -> files hierarchy), `files`, `dependsOnComponents`, `dependedOnByComponents`, `fanIn`, `fanOut`, `couplingBetweenComponents`, `structuralCentrality`, and `circular`.

#### `GET /api/repositories/{id}/dependencies?language=&resolutionStatus=`
Returns `DependencyListResponse` (`totalCount`, `internalCount`, `externalCount`, `unresolvedCount`, `edges`) filterable by `language` (`Python`, `JavaScript`, `TypeScript`, `Java`) and `resolutionStatus` (`INTERNAL`, `EXTERNAL`, `UNRESOLVED`).

#### `GET /api/repositories/{id}/dependencies/graph?language=&relationshipType=`
Returns `DependencyGraphResponse` (`nodes`, `edges`, `stronglyConnectedComponents`, `circularDependencyGroups`) ready for Cytoscape.js rendering. Filterable by `language` and `relationshipType` (`IMPORT`, `FUNCTION_CALL`).

#### `GET /api/repositories/{id}/files/{fileId}/dependencies`
Returns `FileDependencyDetailsResponse` for a specific file: `componentName`, `moduleName`, `outgoingDependencies`, `incomingDependencies`, `outgoingFunctionCalls`, `incomingFunctionCalls`, `unresolvedDependencies`, `unresolvedCalls`, and `metrics`.

#### `GET /api/repositories/{id}/function-calls?resolutionStatus=`
Returns `FunctionCallsResponse` (`resolvedSameFileCount`, `resolvedCrossFileCount`, `externalCount`, `totalUnresolved`, `calls`, `unresolvedCalls`). Filterable by `resolutionStatus` (`RESOLVED_SAME_FILE`, `RESOLVED_CROSS_FILE`, `EXTERNAL`, `UNRESOLVED`).

#### `GET /api/repositories/{id}/dependency-metrics`
Returns `DependencyMetricsResponse` (`circularFileCount`, `sccCount`, `circularDependencyGroups`, `fileMetrics`, `componentMetrics`).

#### `GET /api/repositories/{id}/unresolved-dependencies`
Returns `UnresolvedDependenciesResponse` listing `unresolvedDependencies` (imports) and `unresolvedCalls` (calls) alongside transparent failure/ambiguity reasons.

---

### Structural Metric Definitions

| Metric | Scope | Definition |
| :--- | :--- | :--- |
| `inDegree` | File | Total incoming structural edges (`IMPORT` + `RESOLVED_CROSS_FILE` call edges) pointing to the file. |
| `outDegree` | File | Total outgoing structural edges (internal + external `IMPORT` + cross-file call edges) originating from the file. |
| `fanIn` | File / Component | Count of distinct internal source files (or external components) that depend on this file (or component). |
| `fanOut` | File / Component | Count of distinct internal target files (or target components) that this file (or component) depends on. |
| `internalDependencyCount` | File / Component | Count of resolved `INTERNAL` import dependencies within the repository. |
| `externalDependencyCount` | File / Component | Count of classified `EXTERNAL` package/standard-library imports. |
| `unresolvedDependencyCount` | File / Component | Count of imports whose target could not be reliably established. |
| `dependencyDepth` | File | Longest directed internal dependency path reachable from this file on the SCC condensation DAG (0 for leaf internal nodes). |
| `dependencyConcentration` | File | Ratio `top_target_edges / total_outgoing_edges` (`0.0–1.0`), measuring how concentrated a file's imports are onto its primary dependency target. |
| `couplingBetweenComponents` | Component | `fanIn + fanOut` across distinct sibling components inside the repository (excludes intra-component edges). |
| `structuralCentrality` | File / Component | Normalized degree centrality `(fanIn + fanOut) / max(1, total_nodes - 1)` clamped to `[0.0, 1.0]`. This is a structural connectivity measure, not automatically a defect indicator. |
| `sccId` / `circular` | File / Component | Strongly connected component index computed with Tarjan's algorithm; `circular = true` when an SCC has `size >= 2` or a self-loop. |

*(All structural metrics above remain strictly separate from `GET /api/repositories/{id}/co-changes` historical Git co-change frequencies.)*

---

## 2. Python FastAPI Analysis Engine (`http://localhost:8000`)

### `GET /health`
Reports `ingestion`, `parsers`, `repository_mining`, `dependencies`, `architecture` as `READY`, and `technical_debt`, `evolution`, `prediction` as `NOT_IMPLEMENTED`.

### `POST /analyze`
Executes `ingestion` -> `parsers` -> `repository_mining` -> `dependencies` -> `architecture` and returns full structured JSON for Spring Boot persistence.

### Internal Retrieval Endpoints
- Phase 2: `/analysis/{repositoryId}/summary`, `/files`, `/elements`, `/commits`, `/contributors`, `/co-changes`
- Phase 3: `/analysis/{repositoryId}/architecture`, `/components`, `/components/{componentName}`, `/dependencies/graph`, `/files/{filePath}/dependencies`, `/function-calls`, `/dependency-metrics`, `/unresolved-dependencies`
