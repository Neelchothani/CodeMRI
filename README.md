# CodeMRI — Intelligent Software Evolution and Change-Impact Analysis System

CodeMRI analyses GitHub repositories and builds a unified **Software DNA** profile by combining source-code structure, dependencies, commit history, contributors, issues, technical debt, and software evolution—laying the foundation for ML-driven change-impact prediction.

> **Current Milestone:** Phase 2 — Source Code Intelligence (Tree-sitter: Python, JavaScript, TypeScript, Java) & Git History Mining (Commits, Contributors, Churn, and Historical Co-Change Analysis)

---

## Architecture & Communication Flow

```text
Next.js Frontend (http://localhost:3000)
       │  REST / JSON
       ▼
Spring Boot Backend (http://localhost:8080/api)
       ├──► PostgreSQL Database (localhost:5432/codemri)
       └──► Python FastAPI Analysis Engine (http://localhost:8000)
```

- **Frontend (`frontend/`)**: Next.js 15, React 19, TypeScript, Tailwind CSS, Cytoscape.js, D3.js.
- **Main Backend (`backend/spring-api/`)**: Java 21, Spring Boot 3.4, Spring Data JPA, Spring Validation, Maven.
- **Analysis Engine (`analysis-engine/`)**: Python 3.12, FastAPI, Pydantic, GitPython, Tree-sitter, Scikit-learn.
- **Database (`database/`)**: PostgreSQL 16 (via `docker-compose.yml` or local PostgreSQL).

---

## Repository Structure

```text
CodeMRI/
├── frontend/                  # Next.js dashboard (Dashboard, Analysis, Software DNA, Change Impact, Settings)
├── backend/
│   └── spring-api/            # Spring Boot REST orchestrator (controller, service, repository, entity, dto, config)
├── analysis-engine/           # FastAPI service + modular stubs (ingestion, parsers, repository_mining, dependencies, architecture, technical_debt, evolution, prediction)
├── database/                  # SQL init scripts and schema documentation
├── docs/                      # Architecture and API contract specifications
├── docker-compose.yml         # PostgreSQL container definition
├── .env.example               # Environment variable template
├── .gitignore
└── README.md
```

---

## Prerequisites

- **Node.js** 20+ (verified with Node v24.12.0 & npm 11.6.4)
- **Java** 21 & **Maven** 3.9+ (verified with JDK 21.0.9 & Maven 3.9.11)
- **Python** 3.12+ (verified with Python 3.12.3)
- **Docker & Docker Compose** (for containerized PostgreSQL) or a local PostgreSQL 16+ instance

---

## Environment Setup

1. Copy `.env.example` to `.env` in the repository root:

   ```bash
   cp .env.example .env
   ```

2. Update `POSTGRES_PASSWORD`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD` in `.env` with your local database credentials. Optionally set `GITHUB_API_TOKEN` for higher GitHub REST API rate limits (unauthenticated public access works without a token). Never commit `.env` to Git.

---

## Running the Complete Platform Locally

### 1. Start PostgreSQL (Docker Compose)

```bash
docker compose --env-file .env up -d postgres
```

Wait until the `codemri-postgres` container passes its `pg_isready` health check.

### 2. Start the Python FastAPI Analysis Engine (`:8000`)

```bash
cd analysis-engine
python -m venv .venv

# Windows PowerShell:
.\.venv\Scripts\Activate.ps1
# macOS / Linux:
# source .venv/bin/activate

pip install -r requirements.txt
uvicorn app.main:app --reload --host 0.0.0.0 --port 8000
```

Verify health: `GET http://localhost:8000/health`

### 3. Start the Spring Boot Backend (`:8080`)

Ensure the PostgreSQL environment variables from `.env` are exported in your shell (e.g., `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`), then run:

```bash
cd backend/spring-api
mvn spring-boot:run
```

Verify health: `GET http://localhost:8080/api/health`

> **Note (Isolated Test Mode):** To run Spring Boot without an external PostgreSQL instance during local API smoke checks, use the `test` profile (`H2` in PostgreSQL compatibility mode):
> `mvn spring-boot:test-run -Dspring-boot.run.profiles=test`

### 4. Start the Next.js Frontend (`:3000`)

```bash
cd frontend
npm install
npm run dev
```

Open [http://localhost:3000](http://localhost:3000).

> **Windows TLS Note:** If your local network uses a custom TLS inspection proxy, pass `$env:NODE_USE_SYSTEM_CA = "1"` for npm/Node, `--use-feature=truststore` for pip, and `-Djavax.net.ssl.trustStoreType=Windows-ROOT` for Maven.

---

## Running Tests

- **Analysis Engine (pytest):**
  ```bash
  cd analysis-engine
  .\.venv\Scripts\pytest.exe -v
  ```
- **Spring Boot Backend (JUnit + MockMvc):**
  ```bash
  cd backend/spring-api
  mvn test
  ```
- **Next.js Frontend (ESLint + Production Build):**
  ```bash
  cd frontend
  npm run lint
  npm run build
  ```

---

## Key Endpoints (Phase 2)

- **Spring Boot (`http://localhost:8080/api`)**
  - `GET /api/health` — Backend, PostgreSQL, and Analysis Engine health check
  - `POST /api/repositories` — Validate GitHub URL, fetch metadata, persist `RepositoryEntity`, and trigger Phase 2 pipeline
  - `POST /api/repositories/{id}/analyze` — Re-run analysis with configurable `historyDepth` / `fullHistory`
  - `GET /api/repositories` — List registered repositories
  - `GET /api/repositories/{id}` & `GET /api/repositories/{id}/details` — Status, metadata, and module readiness
  - `GET /api/repositories/{id}/analysis-status` — Latest analysis run status (`parserStatus`, `miningStatus`, history scope)
  - `GET /api/repositories/{id}/summary` — Language distribution, LOC, classes, functions, imports, commits, contributors
  - `GET /api/repositories/{id}/files` & `GET /api/repositories/{id}/files/{fileId}` — Parsed source files, AST elements, imports, and exports
  - `GET /api/repositories/{id}/commits` — Mined commits, activity timeline, and frequently modified files
  - `GET /api/repositories/{id}/contributors` — Contributor activity summary
  - `GET /api/repositories/{id}/co-changes` — Historical co-change pairs
- **FastAPI Analysis Engine (`http://localhost:8000`)**
  - `GET /health` — Service health & module readiness (`ingestion`, `parsers`, `repository_mining` = `READY`)
  - `POST /analyze` — Executes repository ingestion, Tree-sitter AST parsing (`Python`, `JavaScript`, `TypeScript`, `Java`), and GitPython history mining

See [docs/api-contracts.md](docs/api-contracts.md) and [docs/architecture.md](docs/architecture.md) for full details.
