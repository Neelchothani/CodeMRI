from typing import Any, Optional

from app.config import Settings
from app.modules.base import AnalysisModule
from app.modules.ingestion.exceptions import (
    CloneTimeoutError,
    IngestionError,
    InvalidRepositoryError,
    RepositoryTooLargeError,
    RepositoryUnavailableError,
)
from app.modules.ingestion.models import IngestionResult
from app.modules.ingestion.service import ingest_github_repository
from app.modules.ingestion.workspace import cleanup_workspace


class RepositoryIngestionModule(AnalysisModule):
    """Clones and prepares validated GitHub repositories in an isolated workspace (Phase 1)."""

    name = "ingestion"
    implemented = True
    planned_phase = "Phase 1"

    def ingest(
        self,
        *,
        repository_id: str,
        repository_url: str,
        owner: str,
        name: str,
        default_branch: Optional[str] = None,
        settings: Optional[Settings] = None,
    ) -> IngestionResult:
        return ingest_github_repository(
            repository_id=repository_id,
            repository_url=repository_url,
            owner=owner,
            name=name,
            default_branch=default_branch,
            settings=settings,
        )

    def run(self, context: dict[str, Any]) -> dict[str, Any]:
        result = self.ingest(
            repository_id=str(context["repository_id"]),
            repository_url=str(context["repository_url"]),
            owner=str(context["owner"]),
            name=str(context["name"]),
            default_branch=context.get("default_branch"),
        )
        context["ingestion"] = result
        return {
            "workspace_id": result.workspace_id,
            "workspace_path": str(result.workspace_path),
            "head_commit_sha": result.head_commit_sha,
            "file_count": result.file_count,
        }


__all__ = [
    "CloneTimeoutError",
    "IngestionError",
    "IngestionResult",
    "InvalidRepositoryError",
    "RepositoryIngestionModule",
    "RepositoryTooLargeError",
    "RepositoryUnavailableError",
    "cleanup_workspace",
]
