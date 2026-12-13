from pathlib import Path

from app.modules.architecture import ArchitectureRecoveryModule
from app.modules.dependencies import DependencyAnalysisModule
from app.modules.parsers import parse_workspace


def test_architecture_infers_evidenced_components_and_unknown_for_ambiguous_code(tmp_path: Path) -> None:
    # Evidenced Controller, Service, Repository, Testing, and opaque 'mystery' folder
    (tmp_path / "src" / "controllers").mkdir(parents=True)
    (tmp_path / "src" / "services").mkdir(parents=True)
    (tmp_path / "src" / "repositories").mkdir(parents=True)
    (tmp_path / "src" / "mystery").mkdir(parents=True)
    (tmp_path / "tests").mkdir(parents=True)

    (tmp_path / "src" / "controllers" / "user_router.py").write_text(
        """from fastapi import APIRouter
from services.user_service import UserService

class UserController:
    def get_user(self):
        return UserService().fetch()
""",
        encoding="utf-8",
    )
    (tmp_path / "src" / "services" / "user_service.py").write_text(
        """from repositories.user_repo import UserRepository

class UserService:
    def fetch(self):
        return UserRepository().find_all()
""",
        encoding="utf-8",
    )
    (tmp_path / "src" / "repositories" / "user_repo.py").write_text(
        """import sqlalchemy

class UserRepository:
    def find_all(self):
        return []
""",
        encoding="utf-8",
    )
    (tmp_path / "src" / "mystery" / "alpha.py").write_text(
        """def compute(x):
    return x + 1
""",
        encoding="utf-8",
    )
    (tmp_path / "tests" / "test_user.py").write_text(
        """import pytest
from services.user_service import UserService

def test_fetch():
    assert UserService().fetch() == []
""",
        encoding="utf-8",
    )

    parsing = parse_workspace(tmp_path)
    deps = DependencyAnalysisModule().analyze(parsing.files)
    arch = ArchitectureRecoveryModule().recover(
        files=parsing.files,
        dependency_analysis=deps,
    )

    by_name = {c.component_name: c for c in arch.components}

    assert by_name["controllers"].component_type == "Controller"
    assert by_name["controllers"].confidence >= 0.50
    assert len(by_name["controllers"].supporting_evidence) >= 1

    assert by_name["services"].component_type == "Service"
    assert "repositories" in by_name["services"].depends_on_components

    assert by_name["repositories"].component_type == "Data access"
    assert "services" in by_name["repositories"].depended_on_by_components
    assert by_name["repositories"].coupling_between_components >= 1

    assert by_name["tests"].component_type == "Testing"

    # Unconventional folder with no framework/domain evidence must be Unknown / Unclassified
    assert by_name["mystery"].component_type == "Unknown / Unclassified"
    assert by_name["mystery"].confidence == 0.0
