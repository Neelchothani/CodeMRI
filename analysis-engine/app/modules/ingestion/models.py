from dataclasses import dataclass
from datetime import datetime
from pathlib import Path


@dataclass(frozen=True)
class IngestionResult:
    """Internal pipeline output produced by the repository ingestion module."""

    workspace_id: str
    workspace_path: Path
    repository_url: str
    owner: str
    name: str
    default_branch: str
    head_commit_sha: str
    file_count: int
    workspace_size_bytes: int
    started_at: datetime
    completed_at: datetime
