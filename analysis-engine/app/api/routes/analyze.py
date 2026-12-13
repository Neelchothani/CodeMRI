from fastapi import APIRouter, HTTPException

from app.config import get_settings
from app.modules import get_implemented_module_names, get_pending_module_names
from app.modules.ingestion import IngestionError, RepositoryIngestionModule
from app.schemas.analysis import AnalysisRequest, AnalysisResponse

router = APIRouter(tags=["analysis"])


@router.post("/analyze", response_model=AnalysisResponse)
def analyze_repository(payload: AnalysisRequest) -> AnalysisResponse:
    """
    Validate and ingest a public GitHub repository into a controlled workspace.

    Phase 1 behavior: executes the `ingestion` module via GitPython shallow clone,
    returns an opaque workspaceReference (never an OS filesystem path), and lists
    downstream Phase 2+ modules as pending.
    """
    settings = get_settings()
    ingestion_module = RepositoryIngestionModule()

    try:
        result = ingestion_module.ingest(
            repository_id=payload.repository_id,
            repository_url=payload.repository_url,
            owner=payload.owner,
            name=payload.name,
            default_branch=payload.default_branch,
            settings=settings,
        )
    except IngestionError as exc:
        raise HTTPException(
            status_code=exc.http_status,
            detail=exc.message,
        ) from exc

    return AnalysisResponse(
        repositoryId=payload.repository_id,
        repositoryUrl=result.repository_url,
        owner=result.owner,
        name=result.name,
        status="INGESTED",
        pipelineStage=settings.pipeline_stage,
        ingestionStatus="CLONED",
        workspaceReference=result.workspace_id,
        clonedCommitSha=result.head_commit_sha,
        ingestedFileCount=result.file_count,
        ingestionStartedAt=result.started_at,
        ingestionCompletedAt=result.completed_at,
        message=(
            f"Repository {result.owner}/{result.name} cloned (shallow depth=1, "
            f"{result.file_count} files indexed at {result.head_commit_sha[:8]}). "
            "Downstream AST parsing and mining modules are scheduled for Phase 2+."
        ),
        implementedModules=get_implemented_module_names(),
        pendingModules=get_pending_module_names(),
    )
