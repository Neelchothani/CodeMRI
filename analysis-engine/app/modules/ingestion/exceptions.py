class IngestionError(Exception):
    """Base exception for repository ingestion failures."""

    def __init__(
        self,
        message: str,
        *,
        error_code: str = "INGESTION_ERROR",
        http_status: int = 502,
    ) -> None:
        super().__init__(message)
        self.message = message
        self.error_code = error_code
        self.http_status = http_status


class InvalidRepositoryError(IngestionError):
    def __init__(self, message: str) -> None:
        super().__init__(
            message,
            error_code="INVALID_REPOSITORY_URL",
            http_status=422,
        )


class RepositoryUnavailableError(IngestionError):
    def __init__(self, message: str, *, http_status: int = 502) -> None:
        super().__init__(
            message,
            error_code="REPOSITORY_UNAVAILABLE",
            http_status=http_status,
        )


class CloneTimeoutError(IngestionError):
    def __init__(self, message: str) -> None:
        super().__init__(
            message,
            error_code="CLONE_TIMEOUT",
            http_status=504,
        )


class RepositoryTooLargeError(IngestionError):
    def __init__(self, message: str) -> None:
        super().__init__(
            message,
            error_code="REPOSITORY_TOO_LARGE",
            http_status=413,
        )
