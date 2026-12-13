from __future__ import annotations

from datetime import datetime
import re
from typing import Literal, Optional
from pydantic import BaseModel, ConfigDict, Field, field_validator

GITHUB_URL_PATTERN = re.compile(
    r"^https://github\.com/(?P<owner>[A-Za-z0-9](?:[A-Za-z0-9-]{0,37}[A-Za-z0-9])?)/(?P<name>[A-Za-z0-9._-]+?)(?:\.git)?/?$"
)


class AnalysisRequest(BaseModel):
    """Incoming repository analysis request from the Spring Boot orchestrator."""

    model_config = ConfigDict(populate_by_name=True)

    repository_id: str = Field(..., alias="repositoryId", min_length=1)
    repository_url: str = Field(..., alias="repositoryUrl", min_length=1)
    owner: str = Field(..., min_length=1, max_length=128)
    name: str = Field(..., min_length=1, max_length=128)
    default_branch: Optional[str] = Field(default=None, alias="defaultBranch", max_length=128)

    @field_validator("repository_url")
    @classmethod
    def validate_github_url(cls, value: str) -> str:
        normalized = value.strip()
        match = GITHUB_URL_PATTERN.match(normalized)
        if not match or match.group("name") in {".", ".."} or ".." in match.group("name"):
            raise ValueError(
                "repositoryUrl must be a valid public GitHub repository URL (e.g. https://github.com/owner/repo)"
            )
        return normalized


class HealthResponse(BaseModel):
    """Health and module readiness status of the analysis engine."""

    service: str
    status: Literal["UP"]
    version: str
    pythonVersion: str
    pipelineStage: str
    modules: dict[str, Literal["NOT_IMPLEMENTED", "READY"]]


class AnalysisResponse(BaseModel):
    """Structured Phase 1 response returning ingestion results and pipeline status."""

    repositoryId: str
    repositoryUrl: str
    owner: str
    name: str
    status: Literal["INGESTED", "NOT_IMPLEMENTED"]
    pipelineStage: str
    ingestionStatus: Literal["CLONED", "FAILED", "NOT_IMPLEMENTED"]
    workspaceReference: Optional[str] = None
    clonedCommitSha: Optional[str] = None
    ingestedFileCount: Optional[int] = None
    ingestionStartedAt: Optional[datetime] = None
    ingestionCompletedAt: Optional[datetime] = None
    message: str
    implementedModules: list[str]
    pendingModules: list[str]
