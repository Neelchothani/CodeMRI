import os
from pathlib import Path
import re
import shutil
import stat
import time
from typing import Callable

from app.modules.ingestion.exceptions import InvalidRepositoryError, RepositoryTooLargeError

SAFE_WORKSPACE_ID_PATTERN = re.compile(r"^[A-Za-z0-9_-]{1,64}$")


def sanitize_workspace_id(repository_id: str) -> str:
    """Convert a repository identifier into a strict, traversal-safe workspace ID."""
    candidate = repository_id.strip()
    if not SAFE_WORKSPACE_ID_PATTERN.match(candidate):
        raise InvalidRepositoryError(
            "repositoryId contains invalid characters for workspace allocation."
        )
    return f"ws-{candidate}"


def resolve_workspace_path(workspace_root: Path, folder_name: str) -> Path:
    """Resolve a child directory inside workspace_root while blocking path traversal."""
    root_resolved = workspace_root.resolve()
    root_resolved.mkdir(parents=True, exist_ok=True)
    target = (root_resolved / folder_name).resolve()
    if not target.is_relative_to(root_resolved) or target == root_resolved:
        raise InvalidRepositoryError("Resolved workspace path escapes the controlled root.")
    return target


def _handle_readonly_remove(func: Callable[[str], None], path: str, _exc_info: object) -> None:
    try:
        os.chmod(path, stat.S_IWRITE)
    except OSError:
        pass
    for delay in (0.0, 0.1, 0.25, 0.5):
        if delay:
            time.sleep(delay)
        try:
            func(path)
            return
        except PermissionError:
            continue
    func(path)


def cleanup_workspace(path: Path, *, ignore_errors: bool = False) -> None:
    """Safely delete a workspace directory, including read-only Git packfiles on Windows."""
    if not path.exists():
        return
    last_error: OSError | None = None
    for delay in (0.0, 0.2, 0.5, 1.0):
        if delay:
            time.sleep(delay)
        try:
            try:
                shutil.rmtree(path, onexc=_handle_readonly_remove)
            except TypeError:
                # Python < 3.12 compatibility fallback
                shutil.rmtree(path, onerror=_handle_readonly_remove)
            return
        except OSError as exc:
            last_error = exc
    if not ignore_errors and last_error is not None:
        raise last_error


def inspect_cloned_workspace(path: Path, max_size_bytes: int) -> tuple[int, int]:
    """
    Count checked-out source files (excluding .git metadata) and enforce size limits.

    Returns (file_count, total_bytes).
    """
    file_count = 0
    total_bytes = 0

    for root, dirs, files in os.walk(path, followlinks=False):
        if ".git" in dirs:
            # Count .git size toward disk budget, but exclude .git internals from file_count
            git_dir = Path(root) / ".git"
            for g_root, _, g_files in os.walk(git_dir, followlinks=False):
                for g_file in g_files:
                    g_path = Path(g_root) / g_file
                    if not g_path.is_symlink():
                        total_bytes += g_path.stat().st_size
                        if total_bytes > max_size_bytes:
                            raise RepositoryTooLargeError(
                                f"Repository exceeds maximum allowed workspace size of "
                                f"{max_size_bytes // (1024 * 1024)} MB."
                            )
            dirs.remove(".git")

        for filename in files:
            file_path = Path(root) / filename
            if file_path.is_symlink():
                continue
            file_count += 1
            total_bytes += file_path.stat().st_size
            if total_bytes > max_size_bytes:
                raise RepositoryTooLargeError(
                    f"Repository exceeds maximum allowed workspace size of "
                    f"{max_size_bytes // (1024 * 1024)} MB."
                )

    return file_count, total_bytes
