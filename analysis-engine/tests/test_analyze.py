from datetime import datetime, timezone
from pathlib import Path
from unittest.mock import patch

from fastapi.testclient import TestClient

from app.main import app
from app.modules.ingestion import (
    CloneTimeoutError,
    IngestionResult,
    RepositoryUnavailableError,
)

client = TestClient(app)


def test_analyze_valid_request_returns_ingested_status_without_exposing_local_path() -> None:
    now = datetime.now(timezone.utc)
    mock_result = IngestionResult(
        workspace_id="ws-550e8400-e29b-41d4-a716-446655440000",
        workspace_path=Path("/tmp/secret_internal/ws-550e8400"),
        repository_url="https://github.com/octocat/Hello-World",
        owner="octocat",
        name="Hello-World",
        default_branch="master",
        head_commit_sha="7fd1a60b01f91b314f59955a4e4d4e80d8edf11d",
        file_count=3,
        workspace_size_bytes=1024,
        started_at=now,
        completed_at=now,
    )

    payload = {
        "repositoryId": "550e8400-e29b-41d4-a716-446655440000",
        "repositoryUrl": "https://github.com/octocat/Hello-World",
        "owner": "octocat",
        "name": "Hello-World",
        "defaultBranch": "master",
    }

    with patch(
        "app.api.routes.analyze.RepositoryIngestionModule.ingest",
        return_value=mock_result,
    ):
        response = client.post("/analyze", json=payload)

    assert response.status_code == 200
    body = response.json()
    assert body["status"] == "INGESTED"
    assert body["ingestionStatus"] == "CLONED"
    assert body["workspaceReference"] == "ws-550e8400-e29b-41d4-a716-446655440000"
    assert body["clonedCommitSha"] == "7fd1a60b01f91b314f59955a4e4d4e80d8edf11d"
    assert body["ingestedFileCount"] == 3
    assert body["implementedModules"] == ["ingestion"]
    assert len(body["pendingModules"]) == 7
    assert "secret_internal" not in response.text


def test_analyze_rejects_invalid_github_url() -> None:
    payload = {
        "repositoryId": "550e8400-e29b-41d4-a716-446655440000",
        "repositoryUrl": "https://example.com/not-github/repo",
        "owner": "not-github",
        "name": "repo",
    }

    response = client.post("/analyze", json=payload)
    assert response.status_code == 422


def test_analyze_rejects_path_traversal_in_repository_url() -> None:
    payload = {
        "repositoryId": "550e8400-e29b-41d4-a716-446655440000",
        "repositoryUrl": "https://github.com/octocat/../etc",
        "owner": "octocat",
        "name": "..",
    }

    response = client.post("/analyze", json=payload)
    assert response.status_code == 422


def test_analyze_maps_unavailable_repository_to_404() -> None:
    payload = {
        "repositoryId": "550e8400-e29b-41d4-a716-446655440000",
        "repositoryUrl": "https://github.com/octocat/definitely-does-not-exist-xyz",
        "owner": "octocat",
        "name": "definitely-does-not-exist-xyz",
    }

    with patch(
        "app.api.routes.analyze.RepositoryIngestionModule.ingest",
        side_effect=RepositoryUnavailableError("Not found", http_status=404),
    ):
        response = client.post("/analyze", json=payload)

    assert response.status_code == 404


def test_analyze_maps_clone_timeout_to_504() -> None:
    payload = {
        "repositoryId": "550e8400-e29b-41d4-a716-446655440000",
        "repositoryUrl": "https://github.com/octocat/Hello-World",
        "owner": "octocat",
        "name": "Hello-World",
    }

    with patch(
        "app.api.routes.analyze.RepositoryIngestionModule.ingest",
        side_effect=CloneTimeoutError("Clone timed out"),
    ):
        response = client.post("/analyze", json=payload)

    assert response.status_code == 504
