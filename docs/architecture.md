# CodeMRI System Architecture (Phase 0 Foundation)

## Overview

CodeMRI is an Intelligent Software Evolution and Change-Impact Analysis System designed to construct a unified **Software DNA** profile for GitHub repositories by combining:
- Source-code structure & AST symbols
- Module & package dependencies
- Commit history, contributors, and co-change patterns
- Technical debt signals
- Evolution metrics & change-impact prediction

## Service Topology

```text
+-----------------------+
|   Next.js Frontend    |  Port 3000 (React, TypeScript, Tailwind, Cytoscape, D3)
+-----------+-----------+
            | HTTP / REST (JSON)
            v
+-----------------------+
|  Spring Boot Backend  |  Port 8080 (Java 21, Spring Web, Spring Data JPA)
+-----+-----------+-----+
      |           |
      |           +------------------------+
      | HTTP / REST (JSON)                 | JDBC (PostgreSQL)
      v                                    v
+-----------------------+        +-------------------+
| Python Analysis Engine|        |    PostgreSQL     |
|  FastAPI (Port 8000)  |        |    (Port 5432)    |
+-----------------------+        +-------------------+
```

## Responsibilities

1. **Frontend (`frontend/`)**
   - Developer-focused dark-theme dashboard.
   - Submits repository URLs and polls repository analysis status via Spring Boot REST APIs.
   - Houses initial scaffolding for Software DNA (Cytoscape.js / D3.js) and Change Impact views.

2. **Main Backend (`backend/spring-api/`)**
   - Acts as the central application orchestrator and API gateway.
   - Validates and persists repository records in PostgreSQL.
   - Coordinates asynchronous/synchronous calls to the Python Analysis Engine.
   - Exposes unified REST endpoints under `/api/**`.

3. **Analysis Engine (`analysis-engine/`)**
   - Dedicated FastAPI service housing modular analysis packages:
     `ingestion`, `parsers`, `repository_mining`, `dependencies`, `architecture`, `technical_debt`, `evolution`, `prediction`.
   - Currently validates incoming requests and returns a structured `NOT_IMPLEMENTED` pipeline response for Phase 0.

4. **Database (`database/` & PostgreSQL)**
   - Stores repository metadata, lifecycle status, and future Software DNA artifacts.

## Phase Roadmap

- **Phase 0**: Monorepo foundation, service scaffolding, health checks, database wiring, and dashboard shell.
- **Phase 1**: Real GitHub repository URL validation, GitHub REST API metadata retrieval, and controlled GitPython shallow-clone ingestion (`ingestion`).
- **Phase 2 (Current)**: Tree-sitter AST parsing (`parsers` for Python, JavaScript, TypeScript, Java), GitPython commit/contributor/co-change mining (`repository_mining`), PostgreSQL persistence, and Code Structure / Evolution / Co-Change UI views.
- **Phase 3**: Dependency graph extraction (`dependencies`), architecture recovery (`architecture`), technical debt & evolution modeling (`technical_debt`, `evolution`).
- **Phase 4**: ML-driven change-impact prediction (`prediction`).
