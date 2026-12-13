# CodeMRI — Intelligent Software Evolution and Change-Impact Analysis System

CodeMRI analyses GitHub repositories to construct a unified **Software DNA** profile combining source-code structure, dependencies, commit history, contributors, issues, technical debt, and software evolution—establishing the foundation for ML-driven change-impact analysis.

> **Current Stage:** Phase 0 (Working Foundation)

## Repository Structure

```text
codemri/
├── frontend/               # Next.js 16 + React + TypeScript + Tailwind CSS dashboard
├── backend/
│   └── spring-api/         # Java 21 + Spring Boot REST orchestrator
├── analysis-engine/        # Python 3 + FastAPI modular analysis service
├── database/               # PostgreSQL initialization scripts & schema docs
├── docs/                   # Architecture & API contract documentation
├── docker-compose.yml      # PostgreSQL container definition
├── .env.example            # Environment variable template
├── .gitignore
└── README.md
```

Detailed setup and verification instructions are maintained in this file alongside component guides.
