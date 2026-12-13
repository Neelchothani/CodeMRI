from collections import OrderedDict
from threading import Lock
from typing import Optional

from app.schemas.analysis import AnalysisResponse


class BoundedAnalysisStore:
    """Thread-safe bounded in-memory cache of latest analysis results per repository."""

    def __init__(self, max_entries: int = 50) -> None:
        self._max_entries = max_entries
        self._lock = Lock()
        self._entries: OrderedDict[str, AnalysisResponse] = OrderedDict()

    def save(self, repository_id: str, result: AnalysisResponse) -> None:
        with self._lock:
            if repository_id in self._entries:
                self._entries.move_to_end(repository_id)
            self._entries[repository_id] = result
            while len(self._entries) > self._max_entries:
                self._entries.popitem(last=False)

    def get(self, repository_id: str) -> Optional[AnalysisResponse]:
        with self._lock:
            return self._entries.get(repository_id)


analysis_store = BoundedAnalysisStore()
