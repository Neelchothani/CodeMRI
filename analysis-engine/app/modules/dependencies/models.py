from dataclasses import dataclass, field
from typing import Literal, Optional


DependencyType = Literal["IMPORT", "FROM_IMPORT", "STATIC_IMPORT", "REQUIRE"]
DependencyResolutionStatus = Literal["INTERNAL", "EXTERNAL", "UNRESOLVED"]
CallResolutionStatus = Literal[
    "RESOLVED_SAME_FILE", "RESOLVED_CROSS_FILE", "EXTERNAL", "UNRESOLVED"
]


@dataclass(frozen=True)
class ResolvedDependencyEdge:
    source_file: str
    target_file: Optional[str]
    target_identifier: str
    imported_symbol: str
    raw_statement: str
    language: str
    dependency_type: str
    resolution_status: DependencyResolutionStatus
    confidence: float
    evidence: str
    line_number: int


@dataclass(frozen=True)
class UnresolvedDependencyRecord:
    source_file: str
    source_module: str
    imported_symbol: str
    raw_statement: str
    language: str
    dependency_type: str
    reason: str
    line_number: int


@dataclass(frozen=True)
class FunctionCallEdge:
    caller_file: str
    caller_function: str
    callee_file: Optional[str]
    callee_function: str
    call_type: str
    resolution_status: CallResolutionStatus
    confidence: float
    evidence: str
    line_number: int
    call_count: int = 1


@dataclass(frozen=True)
class UnresolvedCallRecord:
    caller_file: str
    caller_function: str
    callee_expression: str
    call_type: str
    reason: str
    line_number: int


@dataclass(frozen=True)
class FileDependencyMetrics:
    file_path: str
    language: str
    in_degree: int
    out_degree: int
    fan_in: int
    fan_out: int
    internal_dependency_count: int
    external_dependency_count: int
    unresolved_dependency_count: int
    dependency_depth: int
    dependency_concentration: float
    structural_centrality: float
    scc_id: int
    is_circular: bool


@dataclass(frozen=True)
class DependencyGraphNode:
    id: str
    label: str
    node_type: Literal["FILE", "EXTERNAL_PACKAGE"]
    language: Optional[str]
    component_name: Optional[str] = None
    in_degree: int = 0
    out_degree: int = 0
    fan_in: int = 0
    fan_out: int = 0
    is_circular: bool = False


@dataclass(frozen=True)
class DependencyGraphEdge:
    id: str
    source: str
    target: str
    relationship_type: Literal["IMPORT", "FUNCTION_CALL"]
    resolution_status: str
    language: Optional[str]
    label: str
    confidence: float


@dataclass(frozen=True)
class DependencyGraphData:
    nodes: list[DependencyGraphNode] = field(default_factory=list)
    edges: list[DependencyGraphEdge] = field(default_factory=list)
    strongly_connected_components: list[list[str]] = field(default_factory=list)
    circular_dependency_groups: list[list[str]] = field(default_factory=list)


@dataclass(frozen=True)
class DependencySummary:
    total_dependencies: int
    internal_dependencies: int
    external_dependencies: int
    unresolved_dependencies: int
    total_function_calls: int
    resolved_same_file_calls: int
    resolved_cross_file_calls: int
    external_calls: int
    unresolved_calls: int
    circular_dependency_count: int


@dataclass(frozen=True)
class DependencyAnalysisOutput:
    summary: DependencySummary
    dependency_edges: list[ResolvedDependencyEdge]
    unresolved_dependencies: list[UnresolvedDependencyRecord]
    function_calls: list[FunctionCallEdge]
    unresolved_calls: list[UnresolvedCallRecord]
    file_metrics: list[FileDependencyMetrics]
    graph: DependencyGraphData
