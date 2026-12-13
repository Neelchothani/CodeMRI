from dataclasses import dataclass, field
from typing import Literal


ComponentClassification = Literal[
    "Presentation",
    "Controller",
    "Service",
    "Data access",
    "Model",
    "Utility",
    "Configuration",
    "Infrastructure",
    "Testing",
    "Unknown / Unclassified",
]


@dataclass(frozen=True)
class ArchitectureModuleNode:
    module_name: str
    files: list[str]


@dataclass(frozen=True)
class ArchitectureComponent:
    component_name: str
    component_type: ComponentClassification
    confidence: float
    supporting_evidence: list[str]
    modules: list[ArchitectureModuleNode]
    files: list[str]
    depends_on_components: list[str]
    depended_on_by_components: list[str]
    fan_in: int
    fan_out: int
    internal_dependency_count: int
    external_dependency_count: int
    unresolved_dependency_count: int
    coupling_between_components: int
    structural_centrality: float
    is_circular: bool


@dataclass(frozen=True)
class ArchitectureRecoveryOutput:
    components: list[ArchitectureComponent]
    file_to_component: dict[str, str]
    file_to_module: dict[str, str]
    classification_counts: dict[str, int]
    circular_component_groups: list[list[str]] = field(default_factory=list)
