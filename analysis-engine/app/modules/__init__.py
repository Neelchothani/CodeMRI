from typing import Literal

from app.modules.architecture import ArchitectureRecoveryModule
from app.modules.base import AnalysisModule
from app.modules.dependencies import DependencyAnalysisModule
from app.modules.evolution import SoftwareEvolutionModule
from app.modules.ingestion import RepositoryIngestionModule
from app.modules.parsers import SourceParsersModule
from app.modules.prediction import ChangeImpactPredictionModule
from app.modules.repository_mining import RepositoryMiningModule
from app.modules.technical_debt import TechnicalDebtModule

PIPELINE_MODULES: list[AnalysisModule] = [
    RepositoryIngestionModule(),
    SourceParsersModule(),
    RepositoryMiningModule(),
    DependencyAnalysisModule(),
    ArchitectureRecoveryModule(),
    TechnicalDebtModule(),
    SoftwareEvolutionModule(),
    ChangeImpactPredictionModule(),
]


def get_module_readiness() -> dict[str, Literal["NOT_IMPLEMENTED", "READY"]]:
    return {
        module.name: ("READY" if module.implemented else "NOT_IMPLEMENTED")
        for module in PIPELINE_MODULES
    }


def get_implemented_module_names() -> list[str]:
    return [module.name for module in PIPELINE_MODULES if module.implemented]


def get_pending_module_names() -> list[str]:
    return [module.name for module in PIPELINE_MODULES if not module.implemented]
