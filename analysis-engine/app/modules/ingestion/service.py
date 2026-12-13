from datetime import datetime, timezone
import gc
import logging
import os
from pathlib import Path
import re
import shutil
import subprocess
import time
from typing import Optional
import uuid

from git import GitCommandError, Repo

from app.config import Settings, get_settings
from app.modules.ingestion.exceptions import (
    CloneTimeoutError,
    IngestionError,
    InvalidRepositoryError,
    RepositoryUnavailableError,
)
from app.modules.ingestion.models import IngestionResult
from app.modules.ingestion.workspace import (
    cleanup_workspace,
    inspect_cloned_workspace,
    resolve_workspace_path,
    sanitize_workspace_id,
)

logger = logging.getLogger(__name__)

STRICT_GITHUB_URL_PATTERN = re.compile(
    r"^https://github\.com/(?P<owner>[A-Za-z0-9](?:[A-Za-z0-9-]{0,37}[A-Za-z0-9])?)/(?P<name>[A-Za-z0-9._-]+?)(?:\.git)?/?$"
)


def validate_canonical_github_url(
    repository_url: str,
    expected_owner: Optional[str] = None,
    expected_name: Optional[str] = None,
) -> tuple[str, str, str]:
    """
    Validate that repository_url is strictly a public GitHub HTTPS URL.

    Returns (canonical_url, owner, name).
    """
    trimmed = repository_url.strip()
    match = STRICT_GITHUB_URL_PATTERN.match(trimmed)
    if not match:
        raise InvalidRepositoryError(
            "Only public GitHub HTTPS URLs are permitted (https://github.com/<owner>/<repo>)."
        )

    owner = match.group("owner")
    name = match.group("name")
    if name in {".", ".."} or ".." in name or name.endswith(".git."):
        raise InvalidRepositoryError("Repository name contains unsafe path segments.")

    if expected_owner and owner.lower() != expected_owner.strip().lower():
        raise InvalidRepositoryError("Repository owner does not match repositoryUrl.")
    if expected_name and name.lower() != expected_name.strip().lower():
        raise InvalidRepositoryError("Repository name does not match repositoryUrl.")

    canonical_url = f"https://github.com/{owner}/{name}.git"
    return canonical_url, owner, name


def _classify_git_error(exc: GitCommandError, owner: str, name: str) -> IngestionError:
    stderr = (exc.stderr or str(exc)).lower()
    if "timed out" in stderr or "timeout" in stderr:
        return CloneTimeoutError(
            f"Cloning {owner}/{name} exceeded the configured timeout limit."
        )
    if (
        "repository not found" in stderr
        or "could not read username" in stderr
        or "authentication failed" in stderr
        or "not found" in stderr
    ):
        return RepositoryUnavailableError(
            f"GitHub repository '{owner}/{name}' is unavailable, private, or does not exist.",
            http_status=404,
        )
    if (
        "could not resolve host" in stderr
        or "failed to connect" in stderr
        or "unable to access" in stderr
        or "connection reset" in stderr
    ):
        return RepositoryUnavailableError(
            f"Network failure while cloning '{owner}/{name}' from GitHub.",
            http_status=502,
        )
    return RepositoryUnavailableError(
        f"Failed to clone '{owner}/{name}': git exited with status {exc.status}.",
        http_status=502,
    )


def ingest_github_repository(
    *,
    repository_id: str,
    repository_url: str,
    owner: str,
    name: str,
    default_branch: Optional[str] = None,
    settings: Optional[Settings] = None,
) -> IngestionResult:
    """
    Shallow-clone a validated GitHub repository into a controlled workspace.

    Safety measures:
    - Restricts URLs strictly to canonical https://github.com/<owner>/<name>.git
    - Disables git hooks, symlinks, fsmonitor, and interactive credential prompts
    - Clones into an isolated staging directory before swapping into the workspace
    - Enforces clone timeout and maximum workspace size
    - Cleans up staging directories on failure
    """
    cfg = settings or get_settings()
    started_at = datetime.now(timezone.utc)

    clone_url, clean_owner, clean_name = validate_canonical_github_url(
        repository_url, expected_owner=owner, expected_name=name
    )
    workspace_id = sanitize_workspace_id(repository_id)
    workspace_root = cfg.resolved_workspace_root
    target_path = resolve_workspace_path(workspace_root, workspace_id)
    staging_path = resolve_workspace_path(
        workspace_root, f"{workspace_id}.staging.{uuid.uuid4().hex[:8]}"
    )

    hooks_null_target = "NUL" if os.name == "nt" else "/dev/null"
    clone_env = {
        **os.environ,
        "GIT_TERMINAL_PROMPT": "0",
        "GIT_CONFIG_COUNT": "5",
        "GIT_CONFIG_KEY_0": "core.symlinks",
        "GIT_CONFIG_VALUE_0": "false",
        "GIT_CONFIG_KEY_1": "core.fsmonitor",
        "GIT_CONFIG_VALUE_1": "false",
        "GIT_CONFIG_KEY_2": "core.hooksPath",
        "GIT_CONFIG_VALUE_2": hooks_null_target,
        "GIT_CONFIG_KEY_3": "http.lowSpeedLimit",
        "GIT_CONFIG_VALUE_3": "1000",
        "GIT_CONFIG_KEY_4": "http.lowSpeedTime",
        "GIT_CONFIG_VALUE_4": str(cfg.clone_timeout_seconds),
    }

    clone_kwargs: dict[str, object] = {
        "depth": 1,
        "single_branch": True,
        "env": clone_env,
    }
    if os.name != "nt":
        clone_kwargs["kill_after_timeout"] = cfg.clone_timeout_seconds
    if default_branch and re.match(r"^[A-Za-z0-9._/-]{1,128}$", default_branch):
        clone_kwargs["branch"] = default_branch

    repo: Optional[Repo] = None
    try:
        logger.info("Starting shallow clone for %s/%s into %s", clean_owner, clean_name, workspace_id)
        repo = Repo.clone_from(clone_url, str(staging_path), **clone_kwargs)

        head_sha = repo.head.commit.hexsha
        try:
            active_branch = repo.active_branch.name
        except TypeError:
            active_branch = default_branch or "HEAD"

        _close_repo_safely(repo)
        repo = None

        file_count, size_bytes = inspect_cloned_workspace(
            staging_path, cfg.max_repo_size_bytes
        )

        # Replace any previous workspace for this repository ID cleanly
        _promote_staging_workspace(staging_path, target_path)

        completed_at = datetime.now(timezone.utc)
        logger.info(
            "Cloned %s/%s (%s, %d files, %d bytes)",
            clean_owner,
            clean_name,
            head_sha[:8],
            file_count,
            size_bytes,
        )

        return IngestionResult(
            workspace_id=workspace_id,
            workspace_path=target_path,
            repository_url=f"https://github.com/{clean_owner}/{clean_name}",
            owner=clean_owner,
            name=clean_name,
            default_branch=active_branch,
            head_commit_sha=head_sha,
            file_count=file_count,
            workspace_size_bytes=size_bytes,
            started_at=started_at,
            completed_at=completed_at,
        )
    except IngestionError:
        _close_repo_safely(repo)
        repo = None
        cleanup_workspace(staging_path, ignore_errors=True)
        raise
    except subprocess.TimeoutExpired as exc:
        _close_repo_safely(repo)
        repo = None
        cleanup_workspace(staging_path, ignore_errors=True)
        raise CloneTimeoutError(
            f"Cloning {clean_owner}/{clean_name} exceeded {cfg.clone_timeout_seconds}s timeout."
        ) from exc
    except GitCommandError as exc:
        _close_repo_safely(repo)
        repo = None
        cleanup_workspace(staging_path, ignore_errors=True)
        raise _classify_git_error(exc, clean_owner, clean_name) from exc
    except OSError as exc:
        _close_repo_safely(repo)
        repo = None
        cleanup_workspace(staging_path, ignore_errors=True)
        raise RepositoryUnavailableError(
            f"Filesystem or process error during ingestion of {clean_owner}/{clean_name}: {exc}",
            http_status=500,
        ) from exc
    except Exception as exc:
        _close_repo_safely(repo)
        repo = None
        cleanup_workspace(staging_path, ignore_errors=True)
        raise RepositoryUnavailableError(
            f"Unexpected error during ingestion of {clean_owner}/{clean_name}: {exc}",
            http_status=500,
        ) from exc
    finally:
        if repo is not None:
            _close_repo_safely(repo)


def _close_repo_safely(repo: Optional[Repo]) -> None:
    if repo is None:
        return
    try:
        repo.git.clear_cache()
    except Exception:
        pass
    try:
        repo.close()
    except Exception:
        pass
    gc.collect()


def _promote_staging_workspace(staging_path: Path, target_path: Path) -> None:
    """
    Atomically swap staging_path into target_path, retrying Windows transient file locks
    (e.g. antivirus/indexer handles right after git clone) and falling back to copytree.
    """
    cleanup_workspace(target_path)
    for delay in (0.0, 0.2, 0.4, 0.8, 1.2, 2.0):
        if delay:
            gc.collect()
            time.sleep(delay)
        try:
            staging_path.rename(target_path)
            return
        except PermissionError:
            continue

    cleanup_workspace(target_path, ignore_errors=True)
    shutil.copytree(staging_path, target_path, symlinks=False, dirs_exist_ok=True)
    cleanup_workspace(staging_path, ignore_errors=True)
