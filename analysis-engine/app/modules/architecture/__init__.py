from typing import Any

from app.modules.architecture.models import (
    ArchitectureComponent,
    ArchitectureModuleNode,
    ArchitectureRecoveryOutput,
    ComponentClassification,
)
from app.modules.architecture.service import recover_architecture
from app.modules.base import AnalysisModule
from app.modules.dependencies.models import DependencyAnalysisOutput
from app.modules.parsers.models import ParsedFileResult


class ArchitectureRecoveryModule(AnalysisModule):
    """Infers architectural components and module boundaries from codebase evidence (Phase 3)."""

    name = "architecture"
    implemented = True
    planned_phase = "Phase 3"

    def recover(
        self,
        *,
        files: list[ParsedFileResult],
        dependency_analysis: DependencyAnalysisOutput,
    ) -> ArchitectureRecoveryOutput:
        return recover_architecture(
            files=files,
            dependency_analysis=dependency_analysis,
        )

    def run(self, context: dict[str, Any]) -> dict[str, Any]:
        parsing_output = context["parsers"]
        dep_output = context["dependencies"]
        output = self.recover(
            files=parsing_output.files,
            dependency_analysis=dep_output,
        )
        context["architecture"] = output
        return {
            "total_components": len(output.components),
            "circular_component_groups": len(output.circular_component_groups),
        }


__all__ = [
    "ArchitectureComponent",
    "ArchitectureModuleNode",
    "ArchitectureRecoveryModule",
    "ArchitectureRecoveryOutput",
    "ComponentClassification",
    "recover_architecture",
]
