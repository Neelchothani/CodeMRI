from pathlib import Path
from typing import Any, Optional

from app.config import Settings
from app.modules.base import AnalysisModule
from app.modules.repository_mining.models import (
    CoChangePair,
    CommitActivityPoint,
    CommitFileChange,
    ContributorSummary,
    FileChangeFrequency,
    MinedCommit,
    MiningOutput,
    MiningSummary,
)
from app.modules.repository_mining.service import mine_repository_history


class RepositoryMiningModule(AnalysisModule):
    """Mines commit history, contributors, file churn, and co-change pairs (Phase 2)."""

    name = "repository_mining"
    implemented = True
    planned_phase = "Phase 2"

    def mine(
        self,
        workspace_path: Path,
        *,
        history_depth: Optional[int] = None,
        full_history: bool = False,
        settings: Optional[Settings] = None,
    ) -> MiningOutput:
        return mine_repository_history(
            workspace_path,
            history_depth=history_depth,
            full_history=full_history,
            settings=settings,
        )

    def run(self, context: dict[str, Any]) -> dict[str, Any]:
        workspace_path = Path(context["workspace_path"])
        output = self.mine(
            workspace_path,
            history_depth=context.get("history_depth"),
            full_history=bool(context.get("full_history", False)),
        )
        context["repository_mining"] = output
        return {
            "total_commits_analysed": output.summary.total_commits_analysed,
            "unique_contributors": output.summary.unique_contributors,
            "total_co_change_pairs": output.summary.total_co_change_pairs,
        }


__all__ = [
    "CoChangePair",
    "CommitActivityPoint",
    "CommitFileChange",
    "ContributorSummary",
    "FileChangeFrequency",
    "MinedCommit",
    "MiningOutput",
    "MiningSummary",
    "RepositoryMiningModule",
    "mine_repository_history",
]
