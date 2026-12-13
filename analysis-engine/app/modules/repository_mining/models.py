from dataclasses import dataclass, field
from datetime import datetime
from typing import Optional


@dataclass(frozen=True)
class CommitFileChange:
    file_path: str
    insertions: int
    deletions: int


@dataclass(frozen=True)
class MinedCommit:
    commit_sha: str
    message: str
    author_name: str
    author_email: str
    committed_at: datetime
    files_changed_count: int
    total_insertions: int
    total_deletions: int
    files: list[CommitFileChange] = field(default_factory=list)


@dataclass(frozen=True)
class ContributorSummary:
    name: str
    email: str
    commit_count: int
    total_insertions: int
    total_deletions: int
    first_commit_at: datetime
    last_commit_at: datetime


@dataclass(frozen=True)
class FileChangeFrequency:
    file_path: str
    change_count: int
    total_insertions: int
    total_deletions: int
    last_modified_at: datetime


@dataclass(frozen=True)
class CommitActivityPoint:
    date: str
    commit_count: int


@dataclass(frozen=True)
class CoChangePair:
    file_a: str
    file_b: str
    co_change_count: int
    first_seen_at: datetime
    last_seen_at: datetime


@dataclass(frozen=True)
class MiningSummary:
    total_commits_analysed: int
    unique_contributors: int
    total_co_change_pairs: int
    history_depth_requested: int
    is_shallow_history: bool
    history_note: Optional[str] = None


@dataclass(frozen=True)
class MiningOutput:
    summary: MiningSummary
    contributors: list[ContributorSummary]
    commits: list[MinedCommit]
    most_frequently_modified_files: list[FileChangeFrequency]
    commit_activity_over_time: list[CommitActivityPoint]
    co_change_relationships: list[CoChangePair]
