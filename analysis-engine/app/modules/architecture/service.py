from collections import Counter, defaultdict
from pathlib import PurePosixPath
from typing import Optional

from app.modules.architecture.models import (
    ArchitectureComponent,
    ArchitectureModuleNode,
    ArchitectureRecoveryOutput,
    ComponentClassification,
)
from app.modules.dependencies.graph_builder import _tarjan_scc
from app.modules.dependencies.models import (
    DependencyAnalysisOutput,
    FileDependencyMetrics,
)
from app.modules.parsers.models import ParsedFileResult

WRAPPER_PREFIXES: tuple[tuple[str, ...], ...] = (
    ("src", "main", "java"),
    ("src", "test", "java"),
    ("src", "main", "kotlin"),
    ("src", "test", "kotlin"),
    ("src", "main"),
    ("src", "test"),
    ("src",),
    ("lib",),
    ("source",),
    ("app",),
    ("packages",),
)


def _strip_wrapper_segments(parts: tuple[str, ...]) -> list[str]:
    for prefix in WRAPPER_PREFIXES:
        if len(parts) > len(prefix) and parts[: len(prefix)] == prefix:
            return list(parts[len(prefix) :])
    return list(parts)


def _common_package_prefix_len(parsed_files: list[ParsedFileResult]) -> list[str]:
    """Find common Java root package segments (e.g. ['com', 'google', 'gson']) to collapse."""
    java_pkgs = [
        f.package_name.split(".")
        for f in parsed_files
        if f.language == "Java" and f.package_name
    ]
    if len(java_pkgs) < 2:
        return []
    common = list(java_pkgs[0])
    for pkg in java_pkgs[1:]:
        limit = min(len(common), len(pkg))
        idx = 0
        while idx < limit and common[idx] == pkg[idx]:
            idx += 1
        common = common[:idx]
        if not common:
            break
    return common


def _assign_component_and_module(
    parsed: ParsedFileResult,
    common_java_prefix: list[str],
) -> tuple[str, str]:
    """
    Determine (component_name, module_name) from directory/package structure.
    """
    p = PurePosixPath(parsed.file_path)
    parts = p.parts

    # Test root detection when Maven `src/test/...` or top-level `tests/` is present
    is_test_root = (
        len(parts) > 1 and parts[0].lower() in {"test", "tests", "__tests__", "spec"}
    ) or (len(parts) >= 2 and parts[0] == "src" and parts[1] == "test")

    stripped = _strip_wrapper_segments(parts)

    if parsed.language == "Java" and parsed.package_name:
        pkg_parts = parsed.package_name.split(".")
        if common_java_prefix and pkg_parts[: len(common_java_prefix)] == common_java_prefix:
            sub_pkg = pkg_parts[len(common_java_prefix) :]
        else:
            sub_pkg = pkg_parts
        if is_test_root:
            comp = f"tests/{sub_pkg[0]}" if sub_pkg else "tests"
            mod = ".".join(sub_pkg) if sub_pkg else "tests"
            return comp, mod
        if sub_pkg:
            comp = sub_pkg[0]
            mod = ".".join(sub_pkg[:2]) if len(sub_pkg) > 1 else sub_pkg[0]
            return comp, mod
        return "core", parsed.package_name

    # Non-Java files
    dirs = stripped[:-1]
    if not dirs:
        # Flat root file: separate obvious test files vs core root
        stem_lower = p.stem.lower()
        if stem_lower.startswith("test_") or stem_lower.endswith(("_test", ".test", ".spec")):
            return "tests", p.stem
        return "root-core", p.stem

    if is_test_root and dirs[0].lower() not in {"test", "tests", "__tests__", "spec"}:
        comp = f"tests/{dirs[0]}"
        mod = "/".join(dirs[:2])
        return comp, mod

    comp = dirs[0]
    mod = "/".join(dirs[:2]) if len(dirs) > 1 else dirs[0]
    return comp, mod


def _classify_component(
    *,
    component_name: str,
    comp_files: list[ParsedFileResult],
    external_targets: set[str],
    metrics_by_file: dict[str, FileDependencyMetrics],
) -> tuple[ComponentClassification, float, list[str]]:
    """
    Classify a recovered component strictly using observable structural,
    naming, symbol, and import evidence. Falls back to 'Unknown / Unclassified'
    if evidence is insufficient.
    """
    scores: dict[ComponentClassification, float] = defaultdict(float)
    evidence_map: dict[ComponentClassification, list[str]] = defaultdict(list)

    comp_lower = component_name.lower()
    file_paths_lower = [f.file_path.lower() for f in comp_files]
    symbol_names_lower = [
        el.name.lower() for f in comp_files for el in f.elements
    ]
    ext_lower = {t.lower() for t in external_targets}
    languages = {f.language for f in comp_files}

    def add(role: ComponentClassification, weight: float, reason: str) -> None:
        scores[role] += weight
        if reason not in evidence_map[role]:
            evidence_map[role].append(reason)

    # 1. Testing evidence
    test_file_hits = sum(
        1
        for fp in file_paths_lower
        if any(seg in fp for seg in ("/test/", "/tests/", "__tests__", "/spec/"))
        or fp.startswith(("test/", "tests/", "__tests__/"))
        or PurePosixPath(fp).name.startswith("test_")
        or any(s in PurePosixPath(fp).name for s in (".test.", ".spec.", "test.java", "tests.py"))
    )
    if test_file_hits > 0:
        ratio = test_file_hits / len(comp_files)
        if ratio >= 0.5 or comp_lower.startswith("test"):
            add("Testing", 0.70, f"{test_file_hits}/{len(comp_files)} files match test naming/directory conventions")
    if any(
        any(tok in e for tok in ("pytest", "unittest", "junit", "mockito", "jest", "vitest", "mocha", "chai", "supertest"))
        for e in ext_lower
    ):
        add("Testing", 0.45, "Imports testing frameworks (e.g., pytest, junit, jest, mockito)")

    # 2. Presentation / UI evidence
    if any(fp.endswith(".tsx") or fp.endswith(".jsx") for fp in file_paths_lower):
        add("Presentation", 0.55, "Contains JSX/TSX UI component source files")
    if any(tok in comp_lower for tok in ("ui", "component", "page", "view", "frontend", "web", "template")):
        add("Presentation", 0.40, f"Component grouping '{component_name}' matches UI/presentation structure")
    if any(any(tok in e for tok in ("react", "next/", "vue", "svelte", "lucide-react", "d3", "cytoscape")) for e in ext_lower):
        add("Presentation", 0.50, "Imports frontend UI / visualization libraries")

    # 3. Controller / API Routing evidence
    if any(tok in comp_lower for tok in ("controller", "route", "router", "endpoint", "api", "handler", "rest")):
        add("Controller", 0.45, f"Component name '{component_name}' indicates request routing/controllers")
    if any("controller" in s or "router" in s or "endpoint" in s for s in symbol_names_lower):
        add("Controller", 0.40, "Defines Controller/Router/Endpoint symbols")
    if any(any(tok in e for tok in ("fastapi", "apiview", "spring.web", "org.springframework.web", "express", "flask.blueprints")) for e in ext_lower):
        add("Controller", 0.40, "Imports HTTP routing/controller frameworks")

    # 4. Data access / Repository evidence
    if any(tok in comp_lower for tok in ("repository", "repositories", "repo", "dao", "store", "persistence", "database", "db")):
        add("Data access", 0.45, f"Component name '{component_name}' indicates persistence/data access")
    if any(s.endswith(("repository", "dao", "store")) for s in symbol_names_lower):
        add("Data access", 0.45, "Defines Repository/DAO/Store symbols")
    if any(any(tok in e for tok in ("sqlalchemy", "psycopg", "prisma", "typeorm", "mongoose", "jakarta.persistence", "javax.persistence", "org.springframework.data", "java.sql")) for e in ext_lower):
        add("Data access", 0.50, "Imports database/ORM/persistence APIs")

    # 5. Model / Schema / DTO / Entity evidence
    if any(tok in comp_lower for tok in ("model", "models", "schema", "schemas", "entity", "entities", "dto", "domain", "types")):
        add("Model", 0.50, f"Component name '{component_name}' indicates data models/schemas/DTOs")
    if any(any(tok in e for tok in ("pydantic", "dataclasses", "typing")) for e in ext_lower) and not scores["Controller"]:
        # Only mild boost when combined with model naming or low fan-out
        avg_fan_out = sum(metrics_by_file[f.file_path].fan_out for f in comp_files if f.file_path in metrics_by_file) / max(1, len(comp_files))
        if avg_fan_out <= 1.5 and any(s.endswith(("dto", "model", "schema", "entity", "response", "request")) for s in symbol_names_lower):
            add("Model", 0.35, "Defines Schema/DTO/Model symbols with low outgoing coupling")
    if any(s.endswith(("entity", "dto", "schema", "model")) for s in symbol_names_lower):
        add("Model", 0.35, "Contains Entity/DTO/Schema/Model declarations")

    # 6. Service / Business Logic evidence
    if any(tok in comp_lower for tok in ("service", "services", "usecase", "business", "engine", "pipeline", "analyzer")):
        add("Service", 0.45, f"Component name '{component_name}' indicates application/domain services")
    if any(s.endswith(("service", "manager", "orchestrator", "analyzer", "processor")) for s in symbol_names_lower):
        add("Service", 0.40, "Defines Service/Analyzer/Orchestrator symbols")

    # 7. Configuration evidence
    if any(tok in comp_lower for tok in ("config", "configuration", "settings", "env", "properties")):
        add("Configuration", 0.55, f"Component name '{component_name}' indicates configuration/settings")
    if any(any(tok in e for tok in ("pydantic_settings", "dotenv", "org.springframework.boot.context.properties")) for e in ext_lower):
        add("Configuration", 0.45, "Imports configuration/settings binding libraries")

    # 8. Infrastructure / Adapters / Clients evidence
    if any(tok in comp_lower for tok in ("infra", "infrastructure", "client", "clients", "adapter", "middleware", "security", "auth", "logging")):
        add("Infrastructure", 0.50, f"Component name '{component_name}' indicates infrastructure/transport adapters")
    if any(any(tok in e for tok in ("httpx", "requests", "urllib", "axios", "java.net.http", "org.springframework.web.client", "logging", "slf4j")) for e in ext_lower):
        add("Infrastructure", 0.35, "Imports HTTP client, transport, or logging infrastructure")

    # 9. Utility / Helpers evidence
    if any(tok in comp_lower for tok in ("util", "utils", "utility", "utilities", "helper", "helpers", "common", "shared", "internal", "stream", "reflect")):
        add("Utility", 0.50, f"Component name '{component_name}' indicates shared utilities/helpers")
    avg_fan_in = sum(metrics_by_file[f.file_path].fan_in for f in comp_files if f.file_path in metrics_by_file) / max(1, len(comp_files))
    avg_fan_out = sum(metrics_by_file[f.file_path].fan_out for f in comp_files if f.file_path in metrics_by_file) / max(1, len(comp_files))
    if avg_fan_in >= 2.0 and avg_fan_out <= 1.0 and not scores:
        add("Utility", 0.50, f"High fan-in ({avg_fan_in:.1f}) and low fan-out ({avg_fan_out:.1f}) across repository")

    if not scores:
        return (
            "Unknown / Unclassified",
            0.0,
            [
                f"No reliable naming, symbol, or framework import signals found for '{component_name}' "
                f"({len(comp_files)} file(s), languages: {', '.join(sorted(languages))})."
            ],
        )

    ranked = sorted(scores.items(), key=lambda kv: (-kv[1], kv[0]))
    best_role, best_score = ranked[0]
    second_score = ranked[1][1] if len(ranked) > 1 else 0.0

    # Require confident separation and minimum threshold of 0.50
    if best_score < 0.50 or (best_score - second_score < 0.10 and best_score < 0.70):
        combined_notes = [
            f"Insufficient or conflicting evidence (top candidate: {best_role} at {best_score:.2f})."
        ]
        combined_notes.extend(evidence_map[best_role][:2])
        return "Unknown / Unclassified", round(min(best_score, 0.45), 2), combined_notes

    confidence = round(min(0.98, best_score), 2)
    return best_role, confidence, evidence_map[best_role]


def recover_architecture(
    *,
    files: list[ParsedFileResult],
    dependency_analysis: DependencyAnalysisOutput,
) -> ArchitectureRecoveryOutput:
    """
    Recover repository architecture hierarchy (Components -> Modules -> Files)
    from directory/package layout, import connectivity, and code symbols.
    """
    if not files:
        return ArchitectureRecoveryOutput(
            components=[],
            file_to_component={},
            file_to_module={},
            classification_counts={},
            circular_component_groups=[],
        )

    common_java_prefix = _common_package_prefix_len(files)
    file_to_comp: dict[str, str] = {}
    file_to_mod: dict[str, str] = {}
    comp_files_map: dict[str, list[ParsedFileResult]] = defaultdict(list)
    comp_modules_map: dict[str, dict[str, list[str]]] = defaultdict(lambda: defaultdict(list))

    for parsed in files:
        comp, mod = _assign_component_and_module(parsed, common_java_prefix)
        file_to_comp[parsed.file_path] = comp
        file_to_mod[parsed.file_path] = mod
        comp_files_map[comp].append(parsed)
        comp_modules_map[comp][mod].append(parsed.file_path)

    metrics_by_file = {m.file_path: m for m in dependency_analysis.file_metrics}

    comp_internal_count: Counter[str] = Counter()
    comp_external_targets: dict[str, set[str]] = defaultdict(set)
    comp_external_count: Counter[str] = Counter()
    comp_unresolved_count: Counter[str] = Counter()
    comp_out_edges: dict[str, Counter[str]] = defaultdict(Counter)
    comp_in_edges: dict[str, Counter[str]] = defaultdict(Counter)
    comp_adj: dict[str, set[str]] = defaultdict(set)

    for edge in dependency_analysis.dependency_edges:
        src_comp = file_to_comp.get(edge.source_file)
        if not src_comp:
            continue
        if edge.resolution_status == "INTERNAL" and edge.target_file:
            dst_comp = file_to_comp.get(edge.target_file)
            if dst_comp == src_comp:
                comp_internal_count[src_comp] += 1
            elif dst_comp:
                comp_out_edges[src_comp][dst_comp] += 1
                comp_in_edges[dst_comp][src_comp] += 1
                comp_adj[src_comp].add(dst_comp)
        elif edge.resolution_status == "EXTERNAL":
            comp_external_count[src_comp] += 1
            comp_external_targets[src_comp].add(edge.target_identifier)
        else:
            comp_unresolved_count[src_comp] += 1

    comp_names = sorted(comp_files_map.keys())
    sccs = _tarjan_scc(comp_names, comp_adj)
    circular_comp_groups = [c for c in sccs if len(c) >= 2]
    circular_comp_names = {name for grp in circular_comp_groups for name in grp}

    norm_denom = max(1, 2 * (len(comp_names) - 1))
    recovered_components: list[ArchitectureComponent] = []
    classification_counts: Counter[str] = Counter()

    for comp_name in comp_names:
        c_files = comp_files_map[comp_name]
        role, confidence, evidence = _classify_component(
            component_name=comp_name,
            comp_files=c_files,
            external_targets=comp_external_targets.get(comp_name, set()),
            metrics_by_file=metrics_by_file,
        )
        classification_counts[role] += 1

        depends_on = sorted(comp_out_edges[comp_name].keys())
        depended_by = sorted(comp_in_edges[comp_name].keys())
        fan_out = sum(comp_out_edges[comp_name].values())
        fan_in = sum(comp_in_edges[comp_name].values())
        cbo = len(set(depends_on) | set(depended_by))
        centrality = round((len(depends_on) + len(depended_by)) / norm_denom, 4) if len(comp_names) > 1 else 0.0

        modules = [
            ArchitectureModuleNode(module_name=mod_name, files=sorted(mod_files))
            for mod_name, mod_files in sorted(comp_modules_map[comp_name].items())
        ]

        recovered_components.append(
            ArchitectureComponent(
                component_name=comp_name,
                component_type=role,
                confidence=confidence,
                supporting_evidence=evidence,
                modules=modules,
                files=sorted(f.file_path for f in c_files),
                depends_on_components=depends_on,
                depended_on_by_components=depended_by,
                fan_in=fan_in,
                fan_out=fan_out,
                internal_dependency_count=comp_internal_count[comp_name],
                external_dependency_count=comp_external_count[comp_name],
                unresolved_dependency_count=comp_unresolved_count[comp_name],
                coupling_between_components=cbo,
                structural_centrality=centrality,
                is_circular=comp_name in circular_comp_names,
            )
        )

    return ArchitectureRecoveryOutput(
        components=recovered_components,
        file_to_component=file_to_comp,
        file_to_module=file_to_mod,
        classification_counts=dict(classification_counts.most_common()),
        circular_component_groups=circular_comp_groups,
    )
