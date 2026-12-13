from functools import lru_cache
from pathlib import Path
import tempfile
from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    """Application settings loaded from environment variables."""

    app_name: str = "CodeMRI Analysis Engine"
    service_id: str = "codemri-analysis-engine"
    version: str = "0.2.0"
    pipeline_stage: str = "phase-1-ingestion"

    host: str = "0.0.0.0"
    port: int = 8000
    env: str = "development"
    log_level: str = "INFO"
    cors_origins: str = "http://localhost:8080"

    workspace_dir: str = ""
    clone_timeout_seconds: int = 60
    max_repo_size_mb: int = 500

    model_config = SettingsConfigDict(
        env_prefix="ANALYSIS_ENGINE_",
        env_file=".env",
        env_file_encoding="utf-8",
        extra="ignore",
    )

    @property
    def cors_origin_list(self) -> list[str]:
        return [origin.strip() for origin in self.cors_origins.split(",") if origin.strip()]

    @property
    def resolved_workspace_root(self) -> Path:
        if self.workspace_dir.strip():
            return Path(self.workspace_dir).expanduser().resolve()
        return (Path(tempfile.gettempdir()) / "codemri_workspaces").resolve()

    @property
    def max_repo_size_bytes(self) -> int:
        return self.max_repo_size_mb * 1024 * 1024


@lru_cache
def get_settings() -> Settings:
    return Settings()
