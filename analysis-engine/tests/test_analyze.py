from fastapi.testclient import TestClient

from app.main import app

client = TestClient(app)


def test_analyze_valid_request_returns_not_implemented_status() -> None:
    payload = {
        "repositoryId": "550e8400-e29b-41d4-a716-446655440000",
        "repositoryUrl": "https://github.com/spring-projects/spring-boot",
        "owner": "spring-projects",
        "name": "spring-boot",
    }

    response = client.post("/analyze", json=payload)
    assert response.status_code == 200

    body = response.json()
    assert body["repositoryId"] == payload["repositoryId"]
    assert body["repositoryUrl"] == payload["repositoryUrl"]
    assert body["owner"] == "spring-projects"
    assert body["name"] == "spring-boot"
    assert body["status"] == "NOT_IMPLEMENTED"
    assert body["pipelineStage"] == "foundation"
    assert body["implementedModules"] == []
    assert len(body["pendingModules"]) == 8


def test_analyze_rejects_invalid_github_url() -> None:
    payload = {
        "repositoryId": "550e8400-e29b-41d4-a716-446655440000",
        "repositoryUrl": "https://example.com/not-github/repo",
        "owner": "not-github",
        "name": "repo",
    }

    response = client.post("/analyze", json=payload)
    assert response.status_code == 422
