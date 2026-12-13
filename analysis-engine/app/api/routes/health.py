import platform
from fastapi import APIRouter

from app.config import get_settings
from app.modules import get_module_readiness
from app.schemas.analysis import HealthResponse

router = APIRouter(tags=["health"])


@router.get("/health", response_model=HealthResponse)
def health_check() -> HealthResponse:
    """Return service liveness and analysis pipeline module readiness."""
    settings = get_settings()
    return HealthResponse(
        service=settings.service_id,
        status="UP",
        version=settings.version,
        pythonVersion=platform.python_version(),
        pipelineStage=settings.pipeline_stage,
        modules=get_module_readiness(),
    )
