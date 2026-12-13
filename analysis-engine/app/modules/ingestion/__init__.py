from typing import Any
from app.modules.base import AnalysisModule


class RepositoryIngestionModule(AnalysisModule):
    """Clones and indexes target GitHub repositories using GitPython (Phase 1)."""

    name = "ingestion"
    implemented = False
    planned_phase = "Phase 1"

    def run(self, context: dict[str, Any]) -> dict[str, Any]:
        raise NotImplementedError(
            "Repository ingestion is scheduled for Phase 1 and is not implemented yet."
        )
