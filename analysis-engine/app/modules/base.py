from abc import ABC, abstractmethod
from typing import Any


class AnalysisModule(ABC):
    """Base interface for all CodeMRI analysis pipeline modules."""

    name: str
    implemented: bool = False
    planned_phase: str

    @abstractmethod
    def run(self, context: dict[str, Any]) -> dict[str, Any]:
        """Execute this analysis stage against the shared pipeline context."""
        raise NotImplementedError(
            f"Module '{self.name}' is scheduled for {self.planned_phase} and is not implemented yet."
        )
