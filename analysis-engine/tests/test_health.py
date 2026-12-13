from fastapi.testclient import TestClient

from app.main import app

client = TestClient(app)


def test_health_endpoint_returns_up_and_module_registry() -> None:
    response = client.get("/health")
    assert response.status_code == 200

    body = response.json()
    assert body["service"] == "codemri-analysis-engine"
    assert body["status"] == "UP"
    assert body["pipelineStage"] == "foundation"

    expected_modules = {
        "ingestion",
        "parsers",
        "repository_mining",
        "dependencies",
        "architecture",
        "technical_debt",
        "evolution",
        "prediction",
    }
    assert set(body["modules"].keys()) == expected_modules
    assert all(state == "NOT_IMPLEMENTED" for state in body["modules"].values())
