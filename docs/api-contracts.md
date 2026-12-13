# CodeMRI API Contracts (Phase 2)

## 1. Spring Boot Backend (`http://localhost:8080/api`)

### `GET /api/health`
Returns backend health along with database and analysis-engine reachability.

### `POST /api/repositories`
Validates a public GitHub repository URL, fetches metadata from GitHub REST API, persists/updates the repository record, triggers the Phase 2 pipeline (`ingestion` -> `parsers` -> `repository_mining`) on FastAPI, and persists extracted AST structures, commits, contributors, and co-change pairs in PostgreSQL.

**Request**
```json
{
  "repositoryUrl": "https://github.com/pallets/flask",
  "historyDepth": 100,
  "fullHistory": false
}
```
(`historyDepth` and `fullHistory` are optional; `{ "repositoryUrl": "..." }` remains valid.)

### `POST /api/repositories/{id}/analyze`
Re-runs the Phase 2 analysis pipeline for an existing registered repository with optional `{ "historyDepth": 200, "fullHistory": false }`.

### `GET /api/repositories`
Lists stored repositories ordered by `createdAt` descending.

### `GET /api/repositories/{id}` & `GET /api/repositories/{id}/details`
Return repository metadata, ingestion telemetry, and live module readiness.

### `GET /api/repositories/{id}/analysis-status`
Returns the latest `AnalysisRun` status (`parserStatus`, `miningStatus`, `historyDepthRequested`, `shallowHistory`, `historyNote`).

### `GET /api/repositories/{id}/summary`
Returns code intelligence & mining summary (language distribution, unsupported languages, file counts, LOC, comment lines, classes, functions, imports, exports, commits, contributors, co-change pairs).

### `GET /api/repositories/{id}/files?language=&search=`
Lists parsed source files for the latest analysis run.

### `GET /api/repositories/{id}/files/{fileId}`
Returns extracted `elements` (classes, interfaces, enums, methods, functions with `parentElementId` and `startLine`/`endLine`), `imports`, and `exports` for a specific file.

### `GET /api/repositories/{id}/commits?limit=50`
Returns recent mined commits with per-file stats, `frequentlyModifiedFiles`, and `commitActivityOverTime`.

### `GET /api/repositories/{id}/contributors`
Returns deduplicated contributors ordered by `commitCount` descending.

### `GET /api/repositories/{id}/co-changes?limit=50`
Returns historical co-change pairs ordered by `coChangeCount` descending (kept separate from direct source dependencies).

---

## 2. Python FastAPI Analysis Engine (`http://localhost:8000`)

### `GET /health`
Reports `ingestion: READY`, `parsers: READY`, `repository_mining: READY`, and remaining 5 modules as `NOT_IMPLEMENTED`.

### `POST /analyze`
Executes `ingestion` -> `parsers` (Tree-sitter: Python, JavaScript, TypeScript, Java) -> `repository_mining` (GitPython commit/contributor/co-change mining) and returns structured results.

### Internal Retrieval Endpoints
- `GET /analysis/{repositoryId}/summary`
- `GET /analysis/{repositoryId}/files`
- `GET /analysis/{repositoryId}/elements`
- `GET /analysis/{repositoryId}/commits`
- `GET /analysis/{repositoryId}/contributors`
- `GET /analysis/{repositoryId}/co-changes`
