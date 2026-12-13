from typing import Any

from app.modules.base import AnalysisModule
from app.modules.dependencies.call_resolver import resolve_function_calls
from app.modules.dependencies.graph_builder import build_dependency_graph_and_metrics
from app.modules.dependencies.import_resolver import resolve_repository_dependencies
from app.modules.dependencies.models import (
    DependencyAnalysisOutput,
    DependencyGraphData,
    DependencyGraphEdge,
    DependencyGraphNode,
    DependencySummary,
    FileDependencyMetrics,
    FunctionCallEdge,
    ResolvedDependencyEdge,
    UnresolvedCallRecord,
    UnresolvedDependencyRecord,
)
from app.modules.parsers.models import ParsedFileResult


class DependencyAnalysisModule(AnalysisModule):
    """
    Resolves cross-file imports, extracts function/method call relationships,
    builds the directed dependency graph, and computes structural coupling metrics (Phase 3).
    """

    name = "dependencies"
    implemented = True
    planned_phase = "Phase 3"

    def analyze(self, files: list[ParsedFileResult]) -> DependencyAnalysisOutput:
        dep_edges, unresolved_deps = resolve_repository_dependencies(files)
        fn_calls, unresolved_calls = resolve_function_calls(files, dep_edges)
        graph, file_metrics = build_dependency_graph_and_metrics(
            files=files,
            dependency_edges=dep_edges,
            function_calls=fn_calls,
        )

        internal_count = sum(1 for e in dep_edges if e.resolution_status == "INTERNAL")
        external_count = sum(1 for e in dep_edges if e.resolution_status == "EXTERNAL")
        unresolved_count = len(unresolved_deps)

        same_file_calls = sum(1 for c in fn_calls if c.resolution_status == "RESOLVED_SAME_FILE")
        cross_file_calls = sum(1 for c in fn_calls if c.resolution_status == "RESOLVED_CROSS_FILE")
        ext_calls = sum(1 for c in fn_calls if c.resolution_status == "EXTERNAL")

        summary = DependencySummary(
            total_dependencies=len(dep_edges),
            internal_dependencies=internal_count,
            external_dependencies=external_count,
            unresolved_dependencies=unresolved_count,
            total_function_calls=len(fn_calls) + len(unresolved_calls),
            resolved_same_file_calls=same_file_calls,
            resolved_cross_file_calls=cross_file_calls,
            external_calls=ext_calls,
            unresolved_calls=len(unresolved_calls),
            circular_dependency_count=len(graph.circular_dependency_groups),
        )

        return DependencyAnalysisOutput(
            summary=summary,
            dependency_edges=dep_edges,
            unresolved_dependencies=unresolved_deps,
            function_calls=fn_calls,
            unresolved_calls=unresolved_calls,
            file_metrics=file_metrics,
            graph=graph,
        )

    def run(self, context: dict[str, Any]) -> dict[str, Any]:
        parsing_output = context["parsers"]
        output = self.analyze(parsing_output.files)
        context["dependencies"] = output
        return {
            "internal_dependencies": output.summary.internal_dependencies,
            "external_dependencies": output.summary.external_dependencies,
            "unresolved_dependencies": output.summary.unresolved_dependencies,
            "circular_dependency_count": output.summary.circular_dependency_count,
        }


__all__ = [
    "DependencyAnalysisModule",
    "DependencyAnalysisOutput",
    "DependencyGraphData",
    "DependencyGraphEdge",
    "DependencyGraphNode",
    "DependencySummary",
    "FileDependencyMetrics",
    "FunctionCallEdge",
    "ResolvedDependencyEdge",
    "UnresolvedCallRecord",
    "UnresolvedDependencyRecord",
]
