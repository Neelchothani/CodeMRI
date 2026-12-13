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
    history_depth: Optional[int] = Field(default=None, alias="historyDepth", ge=1, le=5000)
    full_history: bool = Field(default=False, alias="fullHistory")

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


class CodeElementDto(BaseModel):
    elementKey: str
    parentKey: Optional[str] = None
    elementType: Literal["CLASS", "INTERFACE", "ENUM", "FUNCTION", "METHOD"]
    name: str
    qualifiedName: str
    startLine: int
    endLine: int
    isExported: bool = False


class FileImportDto(BaseModel):
    sourceModule: str
    importedSymbols: str
    importKind: Literal["IMPORT", "FROM_IMPORT", "STATIC_IMPORT", "REQUIRE"]
    rawStatement: str
    lineNumber: int


class FileExportDto(BaseModel):
    exportName: str
    exportKind: str
    sourceModule: Optional[str] = None
    lineNumber: int


class ParsedFileDto(BaseModel):
    filePath: str
    language: str
    lineCount: int
    codeLines: int
    commentLines: int
    functionCount: int
    classCount: int
    importCount: int
    exportCount: int
    hasSyntaxErrors: bool
    parseErrorMessage: Optional[str] = None
    elements: list[CodeElementDto] = []
    imports: list[FileImportDto] = []
    exports: list[FileExportDto] = []


class ParsingSummaryDto(BaseModel):
    totalFilesScanned: int
    supportedFilesParsed: int
    unsupportedFilesCount: int
    skippedFilesCount: int
    syntaxErrorFilesCount: int
    totalLinesOfCode: int
    totalCommentLines: int
    totalClasses: int
    totalFunctions: int
    totalImports: int
    totalExports: int
    languageDistribution: dict[str, int]
    unsupportedLanguages: dict[str, int]


class ParsingResultDto(BaseModel):
    status: Literal["READY", "FAILED", "NOT_IMPLEMENTED"]
    errorMessage: Optional[str] = None
    summary: ParsingSummaryDto
    files: list[ParsedFileDto]


class CommitFileChangeDto(BaseModel):
    filePath: str
    insertions: int
    deletions: int


class CommitDto(BaseModel):
    commitSha: str
    message: str
    authorName: str
    authorEmail: str
    committedAt: datetime
    filesChangedCount: int
    totalInsertions: int
    totalDeletions: int
    files: list[CommitFileChangeDto]


class ContributorDto(BaseModel):
    name: str
    email: str
    commitCount: int
    totalInsertions: int
    totalDeletions: int
    firstCommitAt: datetime
    lastCommitAt: datetime


class FileFrequencyDto(BaseModel):
    filePath: str
    changeCount: int
    totalInsertions: int
    totalDeletions: int
    lastModifiedAt: datetime


class CommitActivityDto(BaseModel):
    date: str
    commitCount: int


class CoChangeDto(BaseModel):
    fileA: str
    fileB: str
    coChangeCount: int
    firstSeenAt: datetime
    lastSeenAt: datetime


class MiningSummaryDto(BaseModel):
    totalCommitsAnalysed: int
    uniqueContributors: int
    totalCoChangePairs: int
    historyDepthRequested: int
    isShallowHistory: bool
    historyNote: Optional[str] = None


class MiningResultDto(BaseModel):
    status: Literal["READY", "FAILED", "NOT_IMPLEMENTED"]
    errorMessage: Optional[str] = None
    summary: MiningSummaryDto
    contributors: list[ContributorDto]
    commits: list[CommitDto]
    mostFrequentlyModifiedFiles: list[FileFrequencyDto]
    commitActivityOverTime: list[CommitActivityDto]
    coChangeRelationships: list[CoChangeDto]


class AnalysisResponse(BaseModel):
    """Structured Phase 2 response containing ingestion, parsing, and mining outputs."""

    repositoryId: str
    repositoryUrl: str
    owner: str
    name: str
    status: Literal["ANALYSED", "PARTIAL", "INGESTED", "NOT_IMPLEMENTED"]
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
    moduleStatuses: dict[str, Literal["READY", "FAILED", "PENDING", "NOT_IMPLEMENTED"]]
    parsing: Optional[ParsingResultDto] = None
    mining: Optional[MiningResultDto] = None
