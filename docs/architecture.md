# CodeMRI System Architecture (Phase 3)

## Overview

CodeMRI is an Intelligent Software Evolution and Change-Impact Analysis System designed to construct a unified **Software DNA** profile for GitHub repositories by combining:
- Source-code structure & AST symbols (`parsers`)
- Cross-file imports, function calls, directed dependency graph & coupling metrics (`dependencies`)
- Evidence-based component & layer recovery (`architecture`)
- Commit history, contributors, and historical co-change patterns (`repository_mining`)
- Future phases: technical debt scoring (`technical_debt`), evolution modeling (`evolution`), and ML-based change-impact prediction (`prediction`)

## Service Topology

```text
+-----------------------+
|   Next.js Frontend    |  Port 3000 (React, TypeScript, Tailwind, Cytoscape, D3)
+-----------+-----------+
            | HTTP / REST (JSON) — NEVER contacts FastAPI directly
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

## Analysis Pipeline (Phase 3)

1. `ingestion` — Controlled shallow Git clone (`GitPython`) into a sandboxed workspace without executing repository code.
2. `parsers` — Multi-language Tree-sitter extraction (`Python`, `JavaScript`, `TypeScript`, `Java`) for classes, functions/methods, imports, exports, package declarations, and AST call sites.
3. `repository_mining` — Configurable-depth Git commit history, contributor deduplication, file churn, and historical co-change pairs (kept separate from structural dependencies).
4. `dependencies` — Cross-file import resolution (`INTERNAL`, `EXTERNAL`, `UNRESOLVED`), static function/method/constructor call resolution (`RESOLVED_SAME_FILE`, `RESOLVED_CROSS_FILE`, `EXTERNAL`, `UNRESOLVED`), directed dependency graph, Tarjan strongly connected component (SCC) cycle detection, and structural coupling metrics.
5. `architecture` — Evidence-based recovery of `Repository -> Components -> Modules -> Files -> Classes/Functions`, classifying architectural layers (`Presentation`, `Controller`, `Service`, `Data access`, `Model`, `Utility`, `Configuration`, `Infrastructure`, `Testing`, or `Unknown / Unclassified` when confidence is below threshold `0.50`).

## Structural Graph & Design Guardrails

- **Graph Semantics**: Nodes represent repository source files (`FILE`) and third-party libraries (`EXTERNAL_PACKAGE`). Edges represent resolved `IMPORT` relationships and `RESOLVED_CROSS_FILE` `FUNCTION_CALL` relationships.
- **No Fabricated Classifications**: Components without clear path, import, or AST symbol evidence are labeled `Unknown / Unclassified`.
- **Separation of Structural vs Historical Coupling**: Git co-change pairs (`co_change_relationships`) are persisted and served completely independently from structural dependency edges (`dependency_edges`) and `dependency_metrics`.
- **Filesystem Path Isolation**: Only repository-relative paths are persisted and exposed in public APIs; OS workspace paths never reach the frontend.

## Known Phase 3 Limitations

- Static AST resolution does not evaluate dynamic imports (`importlib.import_module`, dynamic `require(var)`), runtime dependency injection bindings, or polymorphic virtual dispatch across interfaces without concrete type hints.
- Repositories using TypeScript/Webpack custom `tsconfig` path aliases (`@/...`) may report those imports as `UNRESOLVED` unless directly matched against `src/` fallback paths.
- Local PostgreSQL migration scripts (`V1`–`V4`) target PostgreSQL 16+; isolated API verification also runs on Spring Boot's `test` profile (`H2` in `MODE=PostgreSQL`).

## Phase Roadmap

- **Phase 0**: Monorepo foundation, service scaffolding, health checks, database wiring, and dashboard shell. *(Done)*
- **Phase 1**: Real GitHub URL validation, GitHub REST API metadata retrieval, and controlled GitPython shallow-clone ingestion. *(Done)*
- **Phase 2**: Tree-sitter AST parsing (`Python`, `JavaScript`, `TypeScript`, `Java`) and Git history mining. *(Done)*
- **Phase 3 (Current)**: Cross-file dependency resolution, function call analysis, directed dependency graph, evidence-based architecture recovery, coupling metrics, and Cytoscape.js Architecture Explorer UI. *(Done)*
- **Phase 4+**: Technical debt scoring (`technical_debt`), evolution modeling (`evolution`), unified Software DNA profile, and ML-driven change-impact prediction (`prediction`).
