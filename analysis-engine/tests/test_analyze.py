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
from app.modules.parsers import ParsingOutput, ParsingSummary
from app.modules.repository_mining import MiningOutput, MiningSummary

client = TestClient(app)


def test_analyze_valid_request_runs_phase2_pipeline_and_retrieval_routes(tmp_path: Path) -> None:
    now = datetime.now(timezone.utc)
    mock_ingestion = IngestionResult(
        workspace_id="ws-550e8400-e29b-41d4-a716-446655440000",
        workspace_path=tmp_path,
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
    mock_parsing = ParsingOutput(
        summary=ParsingSummary(
            total_files_scanned=3,
            supported_files_parsed=2,
            unsupported_files_count=1,
            skipped_files_count=0,
            syntax_error_files_count=0,
            total_lines_of_code=20,
            total_comment_lines=2,
            total_classes=1,
            total_functions=2,
            total_imports=1,
            total_exports=0,
            language_distribution={"Python": 2},
            unsupported_languages={"Markdown": 1},
        ),
        files=[],
    )
    mock_mining = MiningOutput(
        summary=MiningSummary(
            total_commits_analysed=5,
            unique_contributors=2,
            total_co_change_pairs=1,
            history_depth_requested=100,
            is_shallow_history=False,
        ),
        contributors=[],
        commits=[],
        most_frequently_modified_files=[],
        commit_activity_over_time=[],
        co_change_relationships=[],
    )

    payload = {
        "repositoryId": "550e8400-e29b-41d4-a716-446655440000",
        "repositoryUrl": "https://github.com/octocat/Hello-World",
        "owner": "octocat",
        "name": "Hello-World",
        "defaultBranch": "master",
    }

    with (
        patch("app.api.routes.analyze.RepositoryIngestionModule.ingest", return_value=mock_ingestion),
        patch("app.api.routes.analyze.SourceParsersModule.parse", return_value=mock_parsing),
        patch("app.api.routes.analyze.RepositoryMiningModule.mine", return_value=mock_mining),
    ):
        response = client.post("/analyze", json=payload)

    assert response.status_code == 200
    body = response.json()
    assert body["status"] == "ANALYSED"
    assert body["ingestionStatus"] == "CLONED"
    assert body["workspaceReference"] == "ws-550e8400-e29b-41d4-a716-446655440000"
    assert body["moduleStatuses"]["ingestion"] == "READY"
    assert body["moduleStatuses"]["parsers"] == "READY"
    assert body["moduleStatuses"]["repository_mining"] == "READY"
    assert body["parsing"]["summary"]["supportedFilesParsed"] == 2
    assert body["mining"]["summary"]["totalCommitsAnalysed"] == 5

    summary_resp = client.get("/analysis/550e8400-e29b-41d4-a716-446655440000/summary")
    assert summary_resp.status_code == 200
    assert summary_resp.json()["parsingSummary"]["totalClasses"] == 1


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
