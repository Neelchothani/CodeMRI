# CodeMRI API Contracts (Phase 0)

## 1. Spring Boot Backend (`http://localhost:8080/api`)

### `GET /api/health`
Returns backend health along with database and analysis-engine reachability.

**Response (`200 OK`)**
```json
{
  "service": "codemri-spring-api",
  "status": "UP",
  "timestamp": "2026-12-13T10:55:00Z",
  "database": {
    "status": "UP",
    "provider": "PostgreSQL"
  },
  "analysisEngine": {
    "status": "UP",
    "url": "http://localhost:8000",
    "pipelineStage": "foundation"
  }
}
```

### `POST /api/repositories`
Submits a GitHub repository URL for registration and forwards an analysis request to the Python Analysis Engine.

**Request**
```json
{
  "repositoryUrl": "https://github.com/spring-projects/spring-boot"
}
```

**Response (`201 Created`)**
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "repositoryUrl": "https://github.com/spring-projects/spring-boot",
  "owner": "spring-projects",
  "name": "spring-boot",
  "status": "PIPELINE_NOT_IMPLEMENTED",
  "analysisEngineStatus": "NOT_IMPLEMENTED",
  "analysisMessage": "Analysis pipeline is not yet implemented (Phase 0 foundation).",
  "createdAt": "2026-12-13T10:55:00Z",
  "updatedAt": "2026-12-13T10:55:01Z"
}
```

### `GET /api/repositories`
Lists stored repositories ordered by `createdAt` descending.

### `GET /api/repositories/{id}`
Returns the repository status summary.

### `GET /api/repositories/{id}/details`
Returns full repository metadata, module readiness state, and the latest analysis engine status message.

---

## 2. Python FastAPI Analysis Engine (`http://localhost:8000`)

### `GET /health`
**Response (`200 OK`)**
```json
{
  "service": "codemri-analysis-engine",
  "status": "UP",
  "version": "0.1.0",
  "pipelineStage": "foundation",
  "modules": {
    "ingestion": "NOT_IMPLEMENTED",
    "parsers": "NOT_IMPLEMENTED",
    "repository_mining": "NOT_IMPLEMENTED",
    "dependencies": "NOT_IMPLEMENTED",
    "architecture": "NOT_IMPLEMENTED",
    "technical_debt": "NOT_IMPLEMENTED",
    "evolution": "NOT_IMPLEMENTED",
    "prediction": "NOT_IMPLEMENTED"
  }
}
```

### `POST /analyze`
**Request**
```json
{
  "repositoryId": "550e8400-e29b-41d4-a716-446655440000",
  "repositoryUrl": "https://github.com/spring-projects/spring-boot",
  "owner": "spring-projects",
  "name": "spring-boot"
}
```

**Response (`200 OK`)**
```json
{
  "repositoryId": "550e8400-e29b-41d4-a716-446655440000",
  "repositoryUrl": "https://github.com/spring-projects/spring-boot",
  "owner": "spring-projects",
  "name": "spring-boot",
  "status": "NOT_IMPLEMENTED",
  "pipelineStage": "foundation",
  "message": "Analysis request validated. The CodeMRI analysis pipeline is not yet implemented.",
  "implementedModules": [],
  "pendingModules": [
    "ingestion",
    "parsers",
    "repository_mining",
    "dependencies",
    "architecture",
    "technical_debt",
    "evolution",
    "prediction"
  ]
}
```
