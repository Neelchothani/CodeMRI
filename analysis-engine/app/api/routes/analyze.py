import logging
from typing import Literal, Optional

from fastapi import APIRouter, HTTPException, Query

from app.config import get_settings
from app.modules import get_implemented_module_names, get_pending_module_names
from app.modules.ingestion import IngestionError, RepositoryIngestionModule
from app.modules.parsers import ParsingOutput, SourceParsersModule
from app.modules.repository_mining import MiningOutput, RepositoryMiningModule
from app.schemas.analysis import (
    AnalysisRequest,
    AnalysisResponse,
    CoChangeDto,
    CodeElementDto,
    CommitActivityDto,
    CommitDto,
    CommitFileChangeDto,
    ContributorDto,
    FileExportDto,
    FileFrequencyDto,
    FileImportDto,
    MiningResultDto,
    MiningSummaryDto,
    ParsedFileDto,
    ParsingResultDto,
    ParsingSummaryDto,
)
from app.services.analysis_store import analysis_store

logger = logging.getLogger(__name__)

router = APIRouter(tags=["analysis"])


def _to_parsing_dto(
    output: Optional[ParsingOutput], error_message: Optional[str]
) -> ParsingResultDto:
    if output is None:
        return ParsingResultDto(
            status="FAILED",
            errorMessage=error_message or "Source parsing failed.",
            summary=ParsingSummaryDto(
                totalFilesScanned=0,
                supportedFilesParsed=0,
                unsupportedFilesCount=0,
                skippedFilesCount=0,
                syntaxErrorFilesCount=0,
                totalLinesOfCode=0,
                totalCommentLines=0,
                totalClasses=0,
                totalFunctions=0,
                totalImports=0,
                totalExports=0,
                languageDistribution={},
                unsupportedLanguages={},
            ),
            files=[],
        )

    s = output.summary
    return ParsingResultDto(
        status="READY",
        errorMessage=None,
        summary=ParsingSummaryDto(
            totalFilesScanned=s.total_files_scanned,
            supportedFilesParsed=s.supported_files_parsed,
            unsupportedFilesCount=s.unsupported_files_count,
            skippedFilesCount=s.skipped_files_count,
            syntaxErrorFilesCount=s.syntax_error_files_count,
            totalLinesOfCode=s.total_lines_of_code,
            totalCommentLines=s.total_comment_lines,
            totalClasses=s.total_classes,
            totalFunctions=s.total_functions,
            totalImports=s.total_imports,
            totalExports=s.total_exports,
            languageDistribution=s.language_distribution,
            unsupportedLanguages=s.unsupported_languages,
        ),
        files=[
            ParsedFileDto(
                filePath=f.file_path,
                language=f.language,
                lineCount=f.line_count,
                codeLines=f.code_lines,
                commentLines=f.comment_lines,
                functionCount=f.function_count,
                classCount=f.class_count,
                importCount=f.import_count,
                exportCount=f.export_count,
                hasSyntaxErrors=f.has_syntax_errors,
                parseErrorMessage=f.parse_error_message,
                elements=[
                    CodeElementDto(
                        elementKey=e.element_key,
                        parentKey=e.parent_key,
                        elementType=e.element_type,
                        name=e.name,
                        qualifiedName=e.qualified_name,
                        startLine=e.start_line,
                        endLine=e.end_line,
                        isExported=e.is_exported,
                    )
                    for e in f.elements
                ],
                imports=[
                    FileImportDto(
                        sourceModule=i.source_module,
                        importedSymbols=i.imported_symbols,
                        importKind=i.import_kind,
                        rawStatement=i.raw_statement,
                        lineNumber=i.line_number,
                    )
                    for i in f.imports
                ],
                exports=[
                    FileExportDto(
                        exportName=ex.export_name,
                        exportKind=ex.export_kind,
                        sourceModule=ex.source_module,
                        lineNumber=ex.line_number,
                    )
                    for ex in f.exports
                ],
            )
            for f in output.files
        ],
    )


def _to_mining_dto(
    output: Optional[MiningOutput], error_message: Optional[str]
) -> MiningResultDto:
    if output is None:
        return MiningResultDto(
            status="FAILED",
            errorMessage=error_message or "Repository history mining failed.",
            summary=MiningSummaryDto(
                totalCommitsAnalysed=0,
                uniqueContributors=0,
                totalCoChangePairs=0,
                historyDepthRequested=0,
                isShallowHistory=True,
                historyNote=error_message,
            ),
            contributors=[],
            commits=[],
            mostFrequentlyModifiedFiles=[],
            commitActivityOverTime=[],
            coChangeRelationships=[],
        )

    s = output.summary
    return MiningResultDto(
        status="READY",
        errorMessage=None,
        summary=MiningSummaryDto(
            totalCommitsAnalysed=s.total_commits_analysed,
            uniqueContributors=s.unique_contributors,
            totalCoChangePairs=s.total_co_change_pairs,
            historyDepthRequested=s.history_depth_requested,
            isShallowHistory=s.is_shallow_history,
            historyNote=s.history_note,
        ),
        contributors=[
            ContributorDto(
                name=c.name,
                email=c.email,
                commitCount=c.commit_count,
                totalInsertions=c.total_insertions,
                totalDeletions=c.total_deletions,
                firstCommitAt=c.first_commit_at,
                lastCommitAt=c.last_commit_at,
            )
            for c in output.contributors
        ],
        commits=[
            CommitDto(
                commitSha=c.commit_sha,
                message=c.message,
                authorName=c.author_name,
                authorEmail=c.author_email,
                committedAt=c.committed_at,
                filesChangedCount=c.files_changed_count,
                totalInsertions=c.total_insertions,
                totalDeletions=c.total_deletions,
                files=[
                    CommitFileChangeDto(
                        filePath=cf.file_path,
                        insertions=cf.insertions,
                        deletions=cf.deletions,
                    )
                    for cf in c.files
                ],
            )
            for c in output.commits
        ],
        mostFrequentlyModifiedFiles=[
            FileFrequencyDto(
                filePath=f.file_path,
                changeCount=f.change_count,
                totalInsertions=f.total_insertions,
                totalDeletions=f.total_deletions,
                lastModifiedAt=f.last_modified_at,
            )
            for f in output.most_frequently_modified_files
        ],
        commitActivityOverTime=[
            CommitActivityDto(date=a.date, commitCount=a.commit_count)
            for a in output.commit_activity_over_time
        ],
        coChangeRelationships=[
            CoChangeDto(
                fileA=p.file_a,
                fileB=p.file_b,
                coChangeCount=p.co_change_count,
                firstSeenAt=p.first_seen_at,
                lastSeenAt=p.last_seen_at,
            )
            for p in output.co_change_relationships
        ],
    )


@router.post("/analyze", response_model=AnalysisResponse)
def analyze_repository(payload: AnalysisRequest) -> AnalysisResponse:
    """
    Execute the Phase 2 pipeline:
    Repository ingestion -> Tree-sitter code parsing -> Git history mining.
    """
    settings = get_settings()
    ingestion_module = RepositoryIngestionModule()
    parsers_module = SourceParsersModule()
    mining_module = RepositoryMiningModule()

    # Stage 1: Ingestion
    try:
        ingestion_result = ingestion_module.ingest(
            repository_id=payload.repository_id,
            repository_url=payload.repository_url,
            owner=payload.owner,
            name=payload.name,
            default_branch=payload.default_branch,
            settings=settings,
        )
    except IngestionError as exc:
        raise HTTPException(status_code=exc.http_status, detail=exc.message) from exc

    # Stage 2: Tree-sitter Source Code Parsing
    parsing_output: Optional[ParsingOutput] = None
    parsing_error: Optional[str] = None
    try:
        parsing_output = parsers_module.parse(
            ingestion_result.workspace_path,
            settings=settings,
        )
    except Exception as exc:
        logger.exception("Tree-sitter parsing failed for %s/%s", payload.owner, payload.name)
        parsing_error = str(exc)

    # Stage 3: Git History Mining
    mining_output: Optional[MiningOutput] = None
    mining_error: Optional[str] = None
    try:
        mining_output = mining_module.mine(
            ingestion_result.workspace_path,
            history_depth=payload.history_depth,
            full_history=payload.full_history,
            settings=settings,
        )
    except Exception as exc:
        logger.exception("Git history mining failed for %s/%s", payload.owner, payload.name)
        mining_error = str(exc)

    parsing_dto = _to_parsing_dto(parsing_output, parsing_error)
    mining_dto = _to_mining_dto(mining_output, mining_error)

    module_statuses: dict[str, Literal["READY", "FAILED", "PENDING", "NOT_IMPLEMENTED"]] = {
        "ingestion": "READY",
        "parsers": parsing_dto.status,
        "repository_mining": mining_dto.status,
        "dependencies": "NOT_IMPLEMENTED",
        "architecture": "NOT_IMPLEMENTED",
        "technical_debt": "NOT_IMPLEMENTED",
        "evolution": "NOT_IMPLEMENTED",
        "prediction": "NOT_IMPLEMENTED",
    }

    overall_status: Literal["ANALYSED", "PARTIAL", "INGESTED"] = (
        "ANALYSED"
        if parsing_dto.status == "READY" and mining_dto.status == "READY"
        else "PARTIAL"
        if parsing_dto.status == "READY" or mining_dto.status == "READY"
        else "INGESTED"
    )

    parsed_count = parsing_dto.summary.supportedFilesParsed
    commits_count = mining_dto.summary.totalCommitsAnalysed
    message = (
        f"Ingested {ingestion_result.owner}/{ingestion_result.name} "
        f"({ingestion_result.file_count} files in workspace); "
        f"parsed {parsed_count} supported source files and mined {commits_count} commits."
    )

    response = AnalysisResponse(
        repositoryId=payload.repository_id,
        repositoryUrl=ingestion_result.repository_url,
        owner=ingestion_result.owner,
        name=ingestion_result.name,
        status=overall_status,
        pipelineStage=settings.pipeline_stage,
        ingestionStatus="CLONED",
        workspaceReference=ingestion_result.workspace_id,
        clonedCommitSha=ingestion_result.head_commit_sha,
        ingestedFileCount=ingestion_result.file_count,
        ingestionStartedAt=ingestion_result.started_at,
        ingestionCompletedAt=ingestion_result.completed_at,
        message=message,
        implementedModules=get_implemented_module_names(),
        pendingModules=get_pending_module_names(),
        moduleStatuses=module_statuses,
        parsing=parsing_dto,
        mining=mining_dto,
    )
    analysis_store.save(payload.repository_id, response)
    return response


def _require_cached_analysis(repository_id: str) -> AnalysisResponse:
    cached = analysis_store.get(repository_id)
    if cached is None:
        raise HTTPException(
            status_code=404,
            detail=f"No cached analysis found in engine memory for repositoryId '{repository_id}'.",
        )
    return cached


@router.get("/analysis/{repository_id}/summary")
def get_analysis_summary(repository_id: str) -> dict[str, object]:
    cached = _require_cached_analysis(repository_id)
    return {
        "repositoryId": cached.repositoryId,
        "status": cached.status,
        "moduleStatuses": cached.moduleStatuses,
        "parsingSummary": cached.parsing.summary if cached.parsing else None,
        "miningSummary": cached.mining.summary if cached.mining else None,
    }


@router.get("/analysis/{repository_id}/files")
def get_analysis_files(
    repository_id: str,
    language: Optional[str] = Query(default=None),
) -> list[ParsedFileDto]:
    cached = _require_cached_analysis(repository_id)
    if not cached.parsing:
        return []
    files = cached.parsing.files
    if language:
        files = [f for f in files if f.language.lower() == language.lower()]
    return files


@router.get("/analysis/{repository_id}/elements")
def get_analysis_elements(
    repository_id: str,
    file_path: Optional[str] = Query(default=None, alias="filePath"),
) -> list[dict[str, object]]:
    cached = _require_cached_analysis(repository_id)
    if not cached.parsing:
        return []
    result: list[dict[str, object]] = []
    for f in cached.parsing.files:
        if file_path and f.filePath != file_path:
            continue
        for el in f.elements:
            result.append({"filePath": f.filePath, **el.model_dump()})
    return result


@router.get("/analysis/{repository_id}/commits")
def get_analysis_commits(repository_id: str) -> list[CommitDto]:
    cached = _require_cached_analysis(repository_id)
    return cached.mining.commits if cached.mining else []


@router.get("/analysis/{repository_id}/contributors")
def get_analysis_contributors(repository_id: str) -> list[ContributorDto]:
    cached = _require_cached_analysis(repository_id)
    return cached.mining.contributors if cached.mining else []


@router.get("/analysis/{repository_id}/co-changes")
def get_analysis_co_changes(repository_id: str) -> list[CoChangeDto]:
    cached = _require_cached_analysis(repository_id)
    return cached.mining.coChangeRelationships if cached.mining else []
