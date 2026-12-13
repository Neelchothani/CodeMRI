from typing import Any
from app.modules.base import AnalysisModule


class SourceParsersModule(AnalysisModule):
    """Extracts AST symbols and file structures via Tree-sitter (Phase 1)."""

    name = "parsers"
    implemented = False
    planned_phase = "Phase 1"

    def run(self, context: dict[str, Any]) -> dict[str, Any]:
        raise NotImplementedError(
            "Tree-sitter AST parsing is scheduled for Phase 1 and is not implemented yet."
        )
