from fastapi.testclient import TestClient

from app.main import app

client = TestClient(app)


def test_health_endpoint_returns_up_and_phase1_module_registry() -> None:
    response = client.get("/health")
    assert response.status_code == 200

    body = response.json()
    assert body["service"] == "codemri-analysis-engine"
    assert body["status"] == "UP"
    assert body["pipelineStage"] == "phase-1-ingestion"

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
    assert body["modules"]["ingestion"] == "READY"
    for mod in expected_modules - {"ingestion"}:
        assert body["modules"][mod] == "NOT_IMPLEMENTED"
