from fastapi import APIRouter

from app.config import get_settings
from app.modules import get_implemented_module_names, get_pending_module_names
from app.schemas.analysis import AnalysisRequest, AnalysisResponse

router = APIRouter(tags=["analysis"])


@router.post("/analyze", response_model=AnalysisResponse)
def analyze_repository(payload: AnalysisRequest) -> AnalysisResponse:
    """
    Validate an incoming repository analysis request.

    Phase 0 foundation behavior: returns a structured status indicating that
    the full repository analysis pipeline is not yet implemented.
    """
    settings = get_settings()
    return AnalysisResponse(
        repositoryId=payload.repository_id,
        repositoryUrl=payload.repository_url,
        owner=payload.owner,
        name=payload.name,
        status="NOT_IMPLEMENTED",
        pipelineStage=settings.pipeline_stage,
        message=(
            "Analysis request validated. The CodeMRI analysis pipeline "
            "is not yet implemented."
        ),
        implementedModules=get_implemented_module_names(),
        pendingModules=get_pending_module_names(),
    )
