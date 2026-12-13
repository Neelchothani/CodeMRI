from fastapi.testclient import TestClient

from app.main import app

client = TestClient(app)


def test_health_endpoint_returns_up_and_phase3_module_registry() -> None:
    response = client.get("/health")
    assert response.status_code == 200

    body = response.json()
    assert body["service"] == "codemri-analysis-engine"
    assert body["status"] == "UP"
    assert body["pipelineStage"] == "phase-3-dependencies-architecture"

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
    for mod in ("ingestion", "parsers", "repository_mining", "dependencies", "architecture"):
        assert body["modules"][mod] == "READY"
    for mod in ("technical_debt", "evolution", "prediction"):
        assert body["modules"][mod] == "NOT_IMPLEMENTED"
