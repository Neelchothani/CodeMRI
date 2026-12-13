from pathlib import Path
from unittest.mock import patch

from git import GitCommandError, Repo
import pytest

from app.config import Settings
from app.modules.ingestion import (
    InvalidRepositoryError,
    RepositoryTooLargeError,
    RepositoryUnavailableError,
    cleanup_workspace,
)
from app.modules.ingestion.service import ingest_github_repository
from app.modules.ingestion.workspace import resolve_workspace_path, sanitize_workspace_id


def test_sanitize_and_resolve_blocks_path_traversal(tmp_path: Path) -> None:
    with pytest.raises(InvalidRepositoryError):
        sanitize_workspace_id("../outside")

    with pytest.raises(InvalidRepositoryError):
        resolve_workspace_path(tmp_path, "../../outside")


def test_ingest_clones_real_git_repo_and_counts_files(tmp_path: Path) -> None:
    # Create a real local source git repository to exercise GitPython shallow cloning
    source_dir = tmp_path / "source_repo"
    source_dir.mkdir()
    src_repo = Repo.init(source_dir)
    (source_dir / "README.md").write_text("# Demo", encoding="utf-8")
    (source_dir / "app.py").write_text("print('hello')\n", encoding="utf-8")
    src_repo.index.add(["README.md", "app.py"])
    src_repo.index.commit("Initial commit")
    expected_sha = src_repo.head.commit.hexsha
    src_repo.close()

    workspace_root = tmp_path / "workspaces"
    settings = Settings(
        workspace_dir=str(workspace_root),
        clone_timeout_seconds=30,
        max_repo_size_mb=50,
    )

    real_clone_from = Repo.clone_from

    def clone_from_local_fixture(_url: str, to_path: str, **kwargs: object) -> Repo:
        # Redirect validated GitHub URL to local fixture repo (drop --branch if default differs)
        local_kwargs = {k: v for k, v in kwargs.items() if k != "branch"}
        return real_clone_from(str(source_dir), to_path, **local_kwargs)

    with patch("app.modules.ingestion.service.Repo.clone_from", side_effect=clone_from_local_fixture):
        result = ingest_github_repository(
            repository_id="repo-123",
            repository_url="https://github.com/octocat/Hello-World",
            owner="octocat",
            name="Hello-World",
            settings=settings,
        )

    assert result.workspace_id == "ws-repo-123"
    assert result.workspace_path.exists()
    assert (result.workspace_path / "README.md").exists()
    assert (result.workspace_path / "app.py").exists()
    assert result.file_count == 2
    assert result.head_commit_sha == expected_sha

    cleanup_workspace(result.workspace_path)
    assert not result.workspace_path.exists()


def test_ingest_cleans_up_staging_on_size_limit_exceeded(tmp_path: Path) -> None:
    source_dir = tmp_path / "big_repo"
    source_dir.mkdir()
    src_repo = Repo.init(source_dir)
    (source_dir / "large.bin").write_bytes(b"x" * (2 * 1024 * 1024))
    src_repo.index.add(["large.bin"])
    src_repo.index.commit("Large file")
    src_repo.close()

    workspace_root = tmp_path / "workspaces"
    settings = Settings(
        workspace_dir=str(workspace_root),
        clone_timeout_seconds=30,
        max_repo_size_mb=1,
    )

    real_clone_from = Repo.clone_from

    def clone_from_local_fixture(_url: str, to_path: str, **kwargs: object) -> Repo:
        local_kwargs = {k: v for k, v in kwargs.items() if k != "branch"}
        return real_clone_from(str(source_dir), to_path, **local_kwargs)

    with patch("app.modules.ingestion.service.Repo.clone_from", side_effect=clone_from_local_fixture):
        with pytest.raises(RepositoryTooLargeError):
            ingest_github_repository(
                repository_id="repo-big",
                repository_url="https://github.com/octocat/Hello-World",
                owner="octocat",
                name="Hello-World",
                settings=settings,
            )

    # Ensure staging and target directories were cleaned up
    assert list(workspace_root.glob("*")) == []


def test_ingest_classifies_network_failure_and_cleans_up(tmp_path: Path) -> None:
    workspace_root = tmp_path / "workspaces"
    settings = Settings(workspace_dir=str(workspace_root))

    err = GitCommandError(
        ["git", "clone"],
        128,
        stderr="fatal: unable to access 'https://github.com/octocat/Hello-World.git/': Could not resolve host: github.com",
    )

    with patch("app.modules.ingestion.service.Repo.clone_from", side_effect=err):
        with pytest.raises(RepositoryUnavailableError) as exc_info:
            ingest_github_repository(
                repository_id="repo-netfail",
                repository_url="https://github.com/octocat/Hello-World",
                owner="octocat",
                name="Hello-World",
                settings=settings,
            )

    assert exc_info.value.http_status == 502
    assert "Network failure" in exc_info.value.message
    assert list(workspace_root.glob("*")) == []
