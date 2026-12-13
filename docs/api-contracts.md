# CodeMRI API Contracts (Phase 1)

## 1. Spring Boot Backend (`http://localhost:8080/api`)

### `GET /api/health`
Returns backend health along with database and analysis-engine reachability.

### `POST /api/repositories`
Validates a public GitHub repository URL, fetches real repository metadata from the GitHub REST API, persists/updates the record in PostgreSQL, triggers shallow-clone ingestion on the Python Analysis Engine (`POST /analyze`), and updates the ingestion status and workspace reference.

**Request**
```json
{
  "repositoryUrl": "https://github.com/octocat/Hello-World"
}
```

**Response (`201 Created`)**
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "repositoryUrl": "https://github.com/octocat/Hello-World",
  "owner": "octocat",
  "name": "Hello-World",
  "status": "INGESTED",
  "analysisEngineStatus": "INGESTED",
  "analysisMessage": "Repository octocat/Hello-World cloned (shallow depth=1, 1 files indexed at 7fd1a60b). Downstream AST parsing and mining modules are scheduled for Phase 2+.",
  "description": "My first repository on GitHub!",
  "defaultBranch": "master",
  "primaryLanguage": null,
  "starsCount": 4078,
  "forksCount": 8008,
  "openIssuesCount": 7652,
  "repoSizeKb": 1,
  "repoCreatedAt": "2011-01-26T19:01:12Z",
  "repoUpdatedAt": "2026-12-13T10:00:00Z",
  "ingestionStatus": "CLONED",
  "workspaceReference": "ws-550e8400-e29b-41d4-a716-446655440000",
  "clonedCommitSha": "7fd1a60b01f91b314f59955a4e4d4e80d8edf11d",
  "ingestedFileCount": 1,
  "ingestionStartedAt": "2026-12-13T11:30:00Z",
  "ingestionCompletedAt": "2026-12-13T11:30:02Z",
  "errorMessage": null,
  "createdAt": "2026-12-13T11:30:00Z",
  "updatedAt": "2026-12-13T11:30:02Z"
}
```

**Error Responses**
- `400 Bad Request`: Invalid or blank GitHub repository URL.
- `404 Not Found`: Repository does not exist or is private on GitHub.
- `422 Unprocessable Entity`: Repository exceeds configured size limit.
- `429 Too Many Requests`: GitHub API rate limit exceeded.
- `502 Bad Gateway` / `504 Gateway Timeout`: Clone failure or timeout during ingestion.
- `503 Service Unavailable`: Network failure reaching GitHub API.

### `GET /api/repositories`
Lists stored repositories ordered by `createdAt` descending.

### `GET /api/repositories/{id}`
Returns the repository status & metadata summary.

### `GET /api/repositories/{id}/details`
Returns full repository metadata, ingestion telemetry, and live module readiness from the analysis engine.

---

## 2. Python FastAPI Analysis Engine (`http://localhost:8000`)

### `GET /health`
Reports `"ingestion": "READY"` and remaining 7 modules (`parsers`, `repository_mining`, `dependencies`, `architecture`, `technical_debt`, `evolution`, `prediction`) as `"NOT_IMPLEMENTED"`.

### `POST /analyze`
Validates the GitHub repository payload, shallow-clones the repository via `GitPython` into a controlled temporary workspace, counts checked-out files, and returns an opaque `workspaceReference` (never an OS filesystem path).
