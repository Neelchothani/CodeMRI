from collections import Counter, defaultdict
from datetime import datetime, timezone
from itertools import combinations
import logging
import os
from pathlib import Path
import re
from typing import Optional

from git import GitCommandError, InvalidGitRepositoryError, Repo

from app.config import Settings, get_settings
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

logger = logging.getLogger(__name__)

RENAME_BRACES_PATTERN = re.compile(r"\{[^{}]*? => ([^{}]*?)\}")


def _normalize_git_stat_path(raw_path: str) -> str:
    """Normalize Git numstat paths, resolving brace or arrow renames cleanly."""
    cleaned = raw_path.strip().strip('"')
    if "=>" in cleaned:
        if "{" in cleaned and "}" in cleaned:
            cleaned = RENAME_BRACES_PATTERN.sub(r"\1", cleaned)
        else:
            cleaned = cleaned.split("=>")[-1].strip()
    return cleaned.replace("//", "/").strip("/")


def _is_shallow_repo(repo: Repo, workspace_path: Path) -> bool:
    if (workspace_path / ".git" / "shallow").exists():
        return True
    try:
        return repo.git.rev_parse("--is-shallow-repository").strip().lower() == "true"
    except GitCommandError:
        return False


def _count_reachable_commits(repo: Repo, cap: int) -> int:
    count = 0
    try:
        for _ in repo.iter_commits(max_count=cap):
            count += 1
    except Exception:
        return count
    return count


def _ensure_history_depth(
    repo: Repo,
    workspace_path: Path,
    *,
    requested_depth: int,
    full_history: bool,
    timeout_seconds: int,
) -> tuple[bool, Optional[str]]:
    """
    Safely fetch additional commit history if the workspace is shallow and deeper
    history was requested. Never raises on unavailable remotes; returns (is_shallow, note).
    """
    is_shallow = _is_shallow_repo(repo, workspace_path)
    if not is_shallow:
        return False, None

    has_origin = any(remote.name == "origin" for remote in repo.remotes)
    if not has_origin:
        return True, "Repository is shallow and has no 'origin' remote; mining available commits."

    current_count = _count_reachable_commits(repo, requested_depth + 1)
    if not full_history and current_count >= requested_depth:
        return True, None

    fetch_env = {
        **os.environ,
        "GIT_TERMINAL_PROMPT": "0",
        "GIT_CONFIG_COUNT": "2",
        "GIT_CONFIG_KEY_0": "http.lowSpeedLimit",
        "GIT_CONFIG_VALUE_0": "1000",
        "GIT_CONFIG_KEY_1": "http.lowSpeedTime",
        "GIT_CONFIG_VALUE_1": str(timeout_seconds),
    }

    try:
        with repo.git.custom_environment(**fetch_env):
            if full_history:
                repo.git.fetch("--unshallow", "origin")
            else:
                repo.git.fetch(f"--depth={requested_depth}", "origin")
        is_shallow_after = _is_shallow_repo(repo, workspace_path)
        note = (
            None
            if not is_shallow_after
            else f"Fetched commit history up to depth={requested_depth}."
        )
        return is_shallow_after, note
    except GitCommandError as exc:
        stderr = (exc.stderr or str(exc)).lower()
        if "unshallow on a complete repository" in stderr:
            return False, None
        logger.warning("Could not fetch deeper Git history: %s", exc)
        return (
            True,
            "Additional Git history could not be fetched from origin; mined available local commits.",
        )


def mine_repository_history(
    workspace_path: Path,
    *,
    history_depth: Optional[int] = None,
    full_history: bool = False,
    settings: Optional[Settings] = None,
) -> MiningOutput:
    """
    Mine commits, contributors, file change frequencies, and historical co-change
    pairs from a cloned Git repository using GitPython.
    """
    cfg = settings or get_settings()
    root_resolved = workspace_path.resolve()
    if not root_resolved.is_dir():
        raise FileNotFoundError("Controlled workspace directory does not exist.")

    requested_depth = (
        cfg.max_history_depth
        if full_history
        else max(1, min(history_depth or cfg.default_history_depth, cfg.max_history_depth))
    )

    repo: Optional[Repo] = None
    try:
        repo = Repo(root_resolved)
    except InvalidGitRepositoryError as exc:
        raise ValueError("Workspace is not a valid Git repository.") from exc

    try:
        # Handle empty repositories with no HEAD commit gracefully
        try:
            _ = repo.head.commit
        except (ValueError, Exception):
            return MiningOutput(
                summary=MiningSummary(
                    total_commits_analysed=0,
                    unique_contributors=0,
                    total_co_change_pairs=0,
                    history_depth_requested=requested_depth,
                    is_shallow_history=True,
                    history_note="Repository has no commits on HEAD.",
                ),
                contributors=[],
                commits=[],
                most_frequently_modified_files=[],
                commit_activity_over_time=[],
                co_change_relationships=[],
            )

        is_shallow, history_note = _ensure_history_depth(
            repo,
            root_resolved,
            requested_depth=requested_depth,
            full_history=full_history,
            timeout_seconds=cfg.history_fetch_timeout_seconds,
        )

        max_commits = cfg.max_history_depth if full_history else requested_depth

        commits_out: list[MinedCommit] = []
        contributor_acc: dict[str, dict[str, object]] = {}
        file_freq_acc: dict[str, dict[str, object]] = {}
        activity_counts: Counter[str] = Counter()
        co_change_acc: dict[tuple[str, str], dict[str, object]] = defaultdict(
            lambda: {"count": 0, "first": None, "last": None}
        )

        for commit in repo.iter_commits(max_count=max_commits):
            committed_at = commit.committed_datetime.astimezone(timezone.utc)
            raw_name = (commit.author.name or "Unknown").strip() or "Unknown"
            raw_email = (commit.author.email or "").strip().lower()
            safe_email = raw_email if raw_email else f"{raw_name.lower().replace(' ', '.')}@unknown.local"

            try:
                stats_files = commit.stats.files
            except Exception as exc:
                logger.warning("Unable to compute stats for commit %s: %s", commit.hexsha, exc)
                stats_files = {}

            file_changes: list[CommitFileChange] = []
            seen_paths: set[str] = set()
            commit_insertions = 0
            commit_deletions = 0

            for raw_path, stat_values in stats_files.items():
                rel_path = _normalize_git_stat_path(str(raw_path))
                if not rel_path or rel_path in seen_paths:
                    continue
                seen_paths.add(rel_path)

                ins = int(stat_values.get("insertions", 0) or 0)
                dels = int(stat_values.get("deletions", 0) or 0)
                commit_insertions += ins
                commit_deletions += dels
                file_changes.append(
                    CommitFileChange(
                        file_path=rel_path,
                        insertions=ins,
                        deletions=dels,
                    )
                )

                f_entry = file_freq_acc.get(rel_path)
                if f_entry is None:
                    file_freq_acc[rel_path] = {
                        "count": 1,
                        "insertions": ins,
                        "deletions": dels,
                        "last": committed_at,
                    }
                else:
                    f_entry["count"] = int(f_entry["count"]) + 1
                    f_entry["insertions"] = int(f_entry["insertions"]) + ins
                    f_entry["deletions"] = int(f_entry["deletions"]) + dels
                    if committed_at > f_entry["last"]:
                        f_entry["last"] = committed_at

            message = (commit.message or "").strip()
            if len(message) > 2000:
                message = message[:1997] + "..."

            commits_out.append(
                MinedCommit(
                    commit_sha=commit.hexsha,
                    message=message,
                    author_name=raw_name,
                    author_email=safe_email,
                    committed_at=committed_at,
                    files_changed_count=len(file_changes),
                    total_insertions=commit_insertions,
                    total_deletions=commit_deletions,
                    files=file_changes,
                )
            )

            c_entry = contributor_acc.get(safe_email)
            if c_entry is None:
                contributor_acc[safe_email] = {
                    "name": raw_name,
                    "email": safe_email,
                    "count": 1,
                    "insertions": commit_insertions,
                    "deletions": commit_deletions,
                    "first": committed_at,
                    "last": committed_at,
                }
            else:
                c_entry["count"] = int(c_entry["count"]) + 1
                c_entry["insertions"] = int(c_entry["insertions"]) + commit_insertions
                c_entry["deletions"] = int(c_entry["deletions"]) + commit_deletions
                if committed_at < c_entry["first"]:
                    c_entry["first"] = committed_at
                if committed_at > c_entry["last"]:
                    c_entry["last"] = committed_at

            activity_counts[committed_at.strftime("%Y-%m-%d")] += 1

            # Historical co-change pairs (kept strictly separate from code dependencies)
            unique_sorted_files = sorted(seen_paths)
            if 2 <= len(unique_sorted_files) <= cfg.max_files_per_commit_cochange:
                for file_a, file_b in combinations(unique_sorted_files, 2):
                    pair = co_change_acc[(file_a, file_b)]
                    pair["count"] = int(pair["count"]) + 1
                    if pair["first"] is None or committed_at < pair["first"]:
                        pair["first"] = committed_at
                    if pair["last"] is None or committed_at > pair["last"]:
                        pair["last"] = committed_at

        contributors_out = sorted(
            (
                ContributorSummary(
                    name=str(v["name"]),
                    email=str(v["email"]),
                    commit_count=int(v["count"]),
                    total_insertions=int(v["insertions"]),
                    total_deletions=int(v["deletions"]),
                    first_commit_at=v["first"],  # type: ignore[arg-type]
                    last_commit_at=v["last"],  # type: ignore[arg-type]
                )
                for v in contributor_acc.values()
            ),
            key=lambda c: (-c.commit_count, c.name.lower()),
        )

        file_freq_out = sorted(
            (
                FileChangeFrequency(
                    file_path=path,
                    change_count=int(v["count"]),
                    total_insertions=int(v["insertions"]),
                    total_deletions=int(v["deletions"]),
                    last_modified_at=v["last"],  # type: ignore[arg-type]
                )
                for path, v in file_freq_acc.items()
            ),
            key=lambda f: (-f.change_count, f.file_path),
        )

        activity_out = [
            CommitActivityPoint(date=day, commit_count=count)
            for day, count in sorted(activity_counts.items())
        ]

        co_changes_out = sorted(
            (
                CoChangePair(
                    file_a=pair[0],
                    file_b=pair[1],
                    co_change_count=int(v["count"]),
                    first_seen_at=v["first"],  # type: ignore[arg-type]
                    last_seen_at=v["last"],  # type: ignore[arg-type]
                )
                for pair, v in co_change_acc.items()
            ),
            key=lambda p: (-p.co_change_count, p.file_a, p.file_b),
        )

        summary = MiningSummary(
            total_commits_analysed=len(commits_out),
            unique_contributors=len(contributors_out),
            total_co_change_pairs=len(co_changes_out),
            history_depth_requested=requested_depth,
            is_shallow_history=is_shallow,
            history_note=history_note,
        )

        return MiningOutput(
            summary=summary,
            contributors=contributors_out,
            commits=commits_out,
            most_frequently_modified_files=file_freq_out,
            commit_activity_over_time=activity_out,
            co_change_relationships=co_changes_out,
        )
    finally:
        if repo is not None:
            repo.close()
