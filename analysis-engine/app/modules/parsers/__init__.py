from pathlib import Path
from typing import Any, Optional

from app.config import Settings
from app.modules.base import AnalysisModule
from app.modules.parsers.models import (
    ExtractedCall,
    ExtractedCodeElement,
    ExtractedExport,
    ExtractedImport,
    ParsedFileResult,
    ParsingOutput,
    ParsingSummary,
)
from app.modules.parsers.registry import ParserRegistry
from app.modules.parsers.service import parse_workspace


class SourceParsersModule(AnalysisModule):
    """Extracts AST symbols, imports, exports, and file metrics via Tree-sitter (Phase 2)."""

    name = "parsers"
    implemented = True
    planned_phase = "Phase 2"

    def parse(
        self,
        workspace_path: Path,
        *,
        settings: Optional[Settings] = None,
    ) -> ParsingOutput:
        return parse_workspace(workspace_path, settings=settings)

    def run(self, context: dict[str, Any]) -> dict[str, Any]:
        workspace_path = Path(context["workspace_path"])
        output = self.parse(workspace_path)
        context["parsers"] = output
        return {
            "supported_files_parsed": output.summary.supported_files_parsed,
            "total_classes": output.summary.total_classes,
            "total_functions": output.summary.total_functions,
            "total_imports": output.summary.total_imports,
        }


__all__ = [
    "ExtractedCall",
    "ExtractedCodeElement",
    "ExtractedExport",
    "ExtractedImport",
    "ParsedFileResult",
    "ParserRegistry",
    "ParsingOutput",
    "ParsingSummary",
    "SourceParsersModule",
    "parse_workspace",
]
