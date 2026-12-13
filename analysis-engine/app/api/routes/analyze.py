import logging
from typing import Literal, Optional

from fastapi import APIRouter, HTTPException, Query

from app.config import get_settings
from app.modules import get_implemented_module_names, get_pending_module_names
from app.modules.architecture import (
    ArchitectureRecoveryModule,
    ArchitectureRecoveryOutput,
)
from app.modules.dependencies import (
    DependencyAnalysisModule,
    DependencyAnalysisOutput,
)
from app.modules.ingestion import IngestionError, RepositoryIngestionModule
from app.modules.parsers import ParsingOutput, SourceParsersModule
from app.modules.repository_mining import MiningOutput, RepositoryMiningModule
from app.schemas.analysis import (
    AnalysisRequest,
    AnalysisResponse,
    ArchitectureComponentDto,
    ArchitectureModuleDto,
    ArchitectureResultDto,
    CoChangeDto,
    CodeElementDto,
    CommitActivityDto,
    CommitDto,
    CommitFileChangeDto,
    ContributorDto,
    DependencyEdgeDto,
    DependencyGraphDto,
    DependencyGraphEdgeDto,
    DependencyGraphNodeDto,
    DependencyResultDto,
    DependencySummaryDto,
    FileDependencyMetricsDto,
    FileExportDto,
    FileFrequencyDto,
    FileImportDto,
    FunctionCallDto,
    MiningResultDto,
    MiningSummaryDto,
    ParsedFileDto,
    ParsingResultDto,
    ParsingSummaryDto,
    UnresolvedCallDto,
    UnresolvedDependencyDto,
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


def _to_dependency_dto(
    output: Optional[DependencyAnalysisOutput],
    error_message: Optional[str],
    file_to_component: Optional[dict[str, str]] = None,
) -> DependencyResultDto:
    if output is None:
        return DependencyResultDto(
            status="FAILED",
            errorMessage=error_message or "Dependency analysis failed.",
            summary=DependencySummaryDto(
                totalDependencies=0,
                internalDependencies=0,
                externalDependencies=0,
                unresolvedDependencies=0,
                totalFunctionCalls=0,
                resolvedSameFileCalls=0,
                resolvedCrossFileCalls=0,
                externalCalls=0,
                unresolvedCalls=0,
                circularDependencyCount=0,
            ),
            dependencyEdges=[],
            unresolvedDependencies=[],
            functionCalls=[],
            unresolvedCalls=[],
            fileMetrics=[],
            graph=DependencyGraphDto(
                nodes=[],
                edges=[],
                stronglyConnectedComponents=[],
                circularDependencyGroups=[],
            ),
        )

    comp_map = file_to_component or {}
    s = output.summary
    return DependencyResultDto(
        status="READY",
        errorMessage=None,
        summary=DependencySummaryDto(
            totalDependencies=s.total_dependencies,
            internalDependencies=s.internal_dependencies,
            externalDependencies=s.external_dependencies,
            unresolvedDependencies=s.unresolved_dependencies,
            totalFunctionCalls=s.total_function_calls,
            resolvedSameFileCalls=s.resolved_same_file_calls,
            resolvedCrossFileCalls=s.resolved_cross_file_calls,
            externalCalls=s.external_calls,
            unresolvedCalls=s.unresolved_calls,
            circularDependencyCount=s.circular_dependency_count,
        ),
        dependencyEdges=[
            DependencyEdgeDto(
                sourceFile=e.source_file,
                targetFile=e.target_file,
                targetIdentifier=e.target_identifier,
                importedSymbol=e.imported_symbol,
                rawStatement=e.raw_statement,
                language=e.language,
                dependencyType=e.dependency_type,
                resolutionStatus=e.resolution_status,
                confidence=e.confidence,
                evidence=e.evidence,
                lineNumber=e.line_number,
            )
            for e in output.dependency_edges
        ],
        unresolvedDependencies=[
            UnresolvedDependencyDto(
                sourceFile=u.source_file,
                sourceModule=u.source_module,
                importedSymbol=u.imported_symbol,
                rawStatement=u.raw_statement,
                language=u.language,
                dependencyType=u.dependency_type,
                reason=u.reason,
                lineNumber=u.line_number,
            )
            for u in output.unresolved_dependencies
        ],
        functionCalls=[
            FunctionCallDto(
                callerFile=c.caller_file,
                callerFunction=c.caller_function,
                calleeFile=c.callee_file,
                calleeFunction=c.callee_function,
                callType=c.call_type,
                resolutionStatus=c.resolution_status,
                confidence=c.confidence,
                evidence=c.evidence,
                lineNumber=c.line_number,
                callCount=c.call_count,
            )
            for c in output.function_calls
        ],
        unresolvedCalls=[
            UnresolvedCallDto(
                callerFile=uc.caller_file,
                callerFunction=uc.caller_function,
                calleeExpression=uc.callee_expression,
                callType=uc.call_type,
                reason=uc.reason,
                lineNumber=uc.line_number,
            )
            for uc in output.unresolved_calls
        ],
        fileMetrics=[
            FileDependencyMetricsDto(
                filePath=m.file_path,
                language=m.language,
                inDegree=m.in_degree,
                outDegree=m.out_degree,
                fanIn=m.fan_in,
                fanOut=m.fan_out,
                internalDependencyCount=m.internal_dependency_count,
                externalDependencyCount=m.external_dependency_count,
                unresolvedDependencyCount=m.unresolved_dependency_count,
                dependencyDepth=m.dependency_depth,
                dependencyConcentration=m.dependency_concentration,
                structuralCentrality=m.structural_centrality,
                sccId=m.scc_id,
                isCircular=m.is_circular,
            )
            for m in output.file_metrics
        ],
        graph=DependencyGraphDto(
            nodes=[
                DependencyGraphNodeDto(
                    id=n.id,
                    label=n.label,
                    nodeType=n.node_type,
                    language=n.language,
                    componentName=comp_map.get(n.id, n.component_name),
                    inDegree=n.in_degree,
                    outDegree=n.out_degree,
                    fanIn=n.fan_in,
                    fanOut=n.fan_out,
                    isCircular=n.is_circular,
                )
                for n in output.graph.nodes
            ],
            edges=[
                DependencyGraphEdgeDto(
                    id=ge.id,
                    source=ge.source,
                    target=ge.target,
                    relationshipType=ge.relationship_type,
                    resolutionStatus=ge.resolution_status,
                    language=ge.language,
                    label=ge.label,
                    confidence=ge.confidence,
                )
                for ge in output.graph.edges
            ],
            stronglyConnectedComponents=output.graph.strongly_connected_components,
            circularDependencyGroups=output.graph.circular_dependency_groups,
        ),
    )


def _to_architecture_dto(
    output: Optional[ArchitectureRecoveryOutput],
    error_message: Optional[str],
) -> ArchitectureResultDto:
    if output is None:
        return ArchitectureResultDto(
            status="FAILED",
            errorMessage=error_message or "Architecture recovery failed.",
            components=[],
            fileToComponent={},
            fileToModule={},
            classificationCounts={},
            circularComponentGroups=[],
        )

    return ArchitectureResultDto(
        status="READY",
        errorMessage=None,
        components=[
            ArchitectureComponentDto(
                componentName=c.component_name,
                componentType=c.component_type,
                confidence=c.confidence,
                supportingEvidence=c.supporting_evidence,
                modules=[
                    ArchitectureModuleDto(moduleName=m.module_name, files=m.files)
                    for m in c.modules
                ],
                files=c.files,
                dependsOnComponents=c.depends_on_components,
                dependedOnByComponents=c.depended_on_by_components,
                fanIn=c.fan_in,
                fanOut=c.fan_out,
                internalDependencyCount=c.internal_dependency_count,
                externalDependencyCount=c.external_dependency_count,
                unresolvedDependencyCount=c.unresolved_dependency_count,
                couplingBetweenComponents=c.coupling_between_components,
                structuralCentrality=c.structural_centrality,
                isCircular=c.is_circular,
            )
            for c in output.components
        ],
        fileToComponent=output.file_to_component,
        fileToModule=output.file_to_module,
        classificationCounts=output.classification_counts,
        circularComponentGroups=output.circular_component_groups,
    )


@router.post("/analyze", response_model=AnalysisResponse)
def analyze_repository(payload: AnalysisRequest) -> AnalysisResponse:
    """
    Execute the Phase 3 pipeline:
    Ingestion -> Tree-sitter Parsing -> Repository Mining -> Dependency Resolution ->
    Function Call Analysis -> Dependency Graph -> Architecture Recovery -> Coupling Metrics.
    """
    settings = get_settings()
    ingestion_module = RepositoryIngestionModule()
    parsers_module = SourceParsersModule()
    mining_module = RepositoryMiningModule()
    dependency_module = DependencyAnalysisModule()
    architecture_module = ArchitectureRecoveryModule()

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

    # Stage 4: Dependency Resolution, Function Call Analysis & Directed Graph
    dependency_output: Optional[DependencyAnalysisOutput] = None
    dependency_error: Optional[str] = None
    if parsing_output is not None:
        try:
            dependency_output = dependency_module.analyze(parsing_output.files)
        except Exception as exc:
            logger.exception("Dependency analysis failed for %s/%s", payload.owner, payload.name)
            dependency_error = str(exc)
    else:
        dependency_error = "Skipped because source parsing did not complete."

    # Stage 5: Architecture Recovery & Component Coupling
    architecture_output: Optional[ArchitectureRecoveryOutput] = None
    architecture_error: Optional[str] = None
    if parsing_output is not None and dependency_output is not None:
        try:
            architecture_output = architecture_module.recover(
                files=parsing_output.files,
                dependency_analysis=dependency_output,
            )
        except Exception as exc:
            logger.exception("Architecture recovery failed for %s/%s", payload.owner, payload.name)
            architecture_error = str(exc)
    else:
        architecture_error = "Skipped because dependency analysis did not complete."

    parsing_dto = _to_parsing_dto(parsing_output, parsing_error)
    mining_dto = _to_mining_dto(mining_output, mining_error)
    file_to_comp = architecture_output.file_to_component if architecture_output else {}
    dep_dto = _to_dependency_dto(dependency_output, dependency_error, file_to_comp)
    arch_dto = _to_architecture_dto(architecture_output, architecture_error)

    module_statuses: dict[str, Literal["READY", "FAILED", "PENDING", "NOT_IMPLEMENTED"]] = {
        "ingestion": "READY",
        "parsers": parsing_dto.status,
        "repository_mining": mining_dto.status,
        "dependencies": dep_dto.status,
        "architecture": arch_dto.status,
        "technical_debt": "NOT_IMPLEMENTED",
        "evolution": "NOT_IMPLEMENTED",
        "prediction": "NOT_IMPLEMENTED",
    }

    ready_stages = [
        parsing_dto.status == "READY",
        mining_dto.status == "READY",
        dep_dto.status == "READY",
        arch_dto.status == "READY",
    ]
    overall_status: Literal["ANALYSED", "PARTIAL", "INGESTED"] = (
        "ANALYSED"
        if all(ready_stages)
        else "PARTIAL"
        if any(ready_stages)
        else "INGESTED"
    )

    parsed_count = parsing_dto.summary.supportedFilesParsed
    commits_count = mining_dto.summary.totalCommitsAnalysed
    comp_count = len(arch_dto.components)
    internal_deps = dep_dto.summary.internalDependencies
    message = (
        f"Ingested {ingestion_result.owner}/{ingestion_result.name} "
        f"({ingestion_result.file_count} files); parsed {parsed_count} files, "
        f"mined {commits_count} commits, resolved {internal_deps} internal dependencies, "
        f"and recovered {comp_count} architectural component(s)."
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
        dependencies=dep_dto,
        architecture=arch_dto,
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
        "dependencySummary": cached.dependencies.summary if cached.dependencies else None,
        "componentCount": len(cached.architecture.components) if cached.architecture else 0,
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


@router.get("/analysis/{repository_id}/architecture")
def get_analysis_architecture(repository_id: str) -> ArchitectureResultDto:
    cached = _require_cached_analysis(repository_id)
    if not cached.architecture:
        raise HTTPException(status_code=404, detail="Architecture data not available.")
    return cached.architecture


@router.get("/analysis/{repository_id}/components")
def get_analysis_components(repository_id: str) -> list[ArchitectureComponentDto]:
    cached = _require_cached_analysis(repository_id)
    return cached.architecture.components if cached.architecture else []


@router.get("/analysis/{repository_id}/components/{component_name:path}")
def get_analysis_component_detail(
    repository_id: str, component_name: str
) -> ArchitectureComponentDto:
    cached = _require_cached_analysis(repository_id)
    if not cached.architecture:
        raise HTTPException(status_code=404, detail="Architecture data not available.")
    for comp in cached.architecture.components:
        if comp.componentName == component_name:
            return comp
    raise HTTPException(
        status_code=404,
        detail=f"Component '{component_name}' not found.",
    )


@router.get("/analysis/{repository_id}/dependencies/graph")
def get_analysis_dependency_graph(repository_id: str) -> DependencyGraphDto:
    cached = _require_cached_analysis(repository_id)
    if not cached.dependencies:
        raise HTTPException(status_code=404, detail="Dependency graph not available.")
    return cached.dependencies.graph


@router.get("/analysis/{repository_id}/files/{file_path:path}/dependencies")
def get_analysis_file_dependencies(
    repository_id: str, file_path: str
) -> dict[str, object]:
    cached = _require_cached_analysis(repository_id)
    if not cached.dependencies:
        raise HTTPException(status_code=404, detail="Dependency data not available.")
    outgoing = [
        e for e in cached.dependencies.dependencyEdges if e.sourceFile == file_path
    ]
    incoming = [
        e for e in cached.dependencies.dependencyEdges if e.targetFile == file_path
    ]
    calls_out = [
        c for c in cached.dependencies.functionCalls if c.callerFile == file_path
    ]
    unresolved_deps = [
        u for u in cached.dependencies.unresolvedDependencies if u.sourceFile == file_path
    ]
    metrics = next(
        (m for m in cached.dependencies.fileMetrics if m.filePath == file_path),
        None,
    )
    return {
        "filePath": file_path,
        "outgoing": outgoing,
        "incoming": incoming,
        "functionCalls": calls_out,
        "unresolvedDependencies": unresolved_deps,
        "metrics": metrics,
    }


@router.get("/analysis/{repository_id}/function-calls")
def get_analysis_function_calls(repository_id: str) -> list[FunctionCallDto]:
    cached = _require_cached_analysis(repository_id)
    return cached.dependencies.functionCalls if cached.dependencies else []


@router.get("/analysis/{repository_id}/dependency-metrics")
def get_analysis_dependency_metrics(repository_id: str) -> list[FileDependencyMetricsDto]:
    cached = _require_cached_analysis(repository_id)
    return cached.dependencies.fileMetrics if cached.dependencies else []


@router.get("/analysis/{repository_id}/unresolved-dependencies")
def get_analysis_unresolved_dependencies(repository_id: str) -> dict[str, object]:
    cached = _require_cached_analysis(repository_id)
    if not cached.dependencies:
        return {"dependencies": [], "functionCalls": []}
    return {
        "dependencies": cached.dependencies.unresolvedDependencies,
        "functionCalls": cached.dependencies.unresolvedCalls,
    }
