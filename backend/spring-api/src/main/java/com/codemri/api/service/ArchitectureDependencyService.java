package com.codemri.api.service;

import com.codemri.api.dto.AnalysisEngineResponse;
import com.codemri.api.dto.ArchitectureComponentDetailResponse;
import com.codemri.api.dto.ArchitectureComponentSummaryDto;
import com.codemri.api.dto.ArchitectureOverviewResponse;
import com.codemri.api.dto.DependencyEdgeDto;
import com.codemri.api.dto.DependencyGraphResponse;
import com.codemri.api.dto.DependencyListResponse;
import com.codemri.api.dto.DependencyMetricItemDto;
import com.codemri.api.dto.DependencyMetricsResponse;
import com.codemri.api.dto.FileDependencyDetailsResponse;
import com.codemri.api.dto.FunctionCallDto;
import com.codemri.api.dto.FunctionCallsResponse;
import com.codemri.api.dto.UnresolvedCallItemDto;
import com.codemri.api.dto.UnresolvedDependenciesResponse;
import com.codemri.api.dto.UnresolvedDependencyItemDto;
import com.codemri.api.entity.AnalysisRunEntity;
import com.codemri.api.entity.ArchitectureComponentEntity;
import com.codemri.api.entity.ComponentFileMappingEntity;
import com.codemri.api.entity.DependencyEdgeEntity;
import com.codemri.api.entity.DependencyMetricEntity;
import com.codemri.api.entity.FunctionCallEdgeEntity;
import com.codemri.api.entity.SourceFileEntity;
import com.codemri.api.entity.UnresolvedDependencyEntity;
import com.codemri.api.entity.UnresolvedFunctionCallEntity;
import com.codemri.api.exception.ResourceNotFoundException;
import com.codemri.api.repository.AnalysisRunRepository;
import com.codemri.api.repository.ArchitectureComponentRepository;
import com.codemri.api.repository.ComponentFileMappingRepository;
import com.codemri.api.repository.DependencyEdgeRepository;
import com.codemri.api.repository.DependencyMetricRepository;
import com.codemri.api.repository.FunctionCallEdgeRepository;
import com.codemri.api.repository.RepositoryEntityRepository;
import com.codemri.api.repository.SourceFileRepository;
import com.codemri.api.repository.UnresolvedDependencyRepository;
import com.codemri.api.repository.UnresolvedFunctionCallRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

@Service
public class ArchitectureDependencyService {

    private final RepositoryEntityRepository repositoryRepository;
    private final AnalysisRunRepository analysisRunRepository;
    private final SourceFileRepository sourceFileRepository;
    private final DependencyEdgeRepository dependencyEdgeRepository;
    private final UnresolvedDependencyRepository unresolvedDependencyRepository;
    private final FunctionCallEdgeRepository functionCallEdgeRepository;
    private final UnresolvedFunctionCallRepository unresolvedFunctionCallRepository;
    private final ArchitectureComponentRepository architectureComponentRepository;
    private final ComponentFileMappingRepository componentFileMappingRepository;
    private final DependencyMetricRepository dependencyMetricRepository;
    private final ObjectMapper objectMapper;

    public ArchitectureDependencyService(
            RepositoryEntityRepository repositoryRepository,
            AnalysisRunRepository analysisRunRepository,
            SourceFileRepository sourceFileRepository,
            DependencyEdgeRepository dependencyEdgeRepository,
            UnresolvedDependencyRepository unresolvedDependencyRepository,
            FunctionCallEdgeRepository functionCallEdgeRepository,
            UnresolvedFunctionCallRepository unresolvedFunctionCallRepository,
            ArchitectureComponentRepository architectureComponentRepository,
            ComponentFileMappingRepository componentFileMappingRepository,
            DependencyMetricRepository dependencyMetricRepository,
            ObjectMapper objectMapper
    ) {
        this.repositoryRepository = repositoryRepository;
        this.analysisRunRepository = analysisRunRepository;
        this.sourceFileRepository = sourceFileRepository;
        this.dependencyEdgeRepository = dependencyEdgeRepository;
        this.unresolvedDependencyRepository = unresolvedDependencyRepository;
        this.functionCallEdgeRepository = functionCallEdgeRepository;
        this.unresolvedFunctionCallRepository = unresolvedFunctionCallRepository;
        this.architectureComponentRepository = architectureComponentRepository;
        this.componentFileMappingRepository = componentFileMappingRepository;
        this.dependencyMetricRepository = dependencyMetricRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public ArchitectureOverviewResponse getArchitectureOverview(UUID repositoryId) {
        requireRepoExists(repositoryId);
        AnalysisRunEntity run = latestRunOrNull(repositoryId);
        if (run == null) {
            return new ArchitectureOverviewResponse(
                    repositoryId, null, "PENDING", "PENDING",
                    0, 0, 0, 0, 0, 0, 0, 0,
                    Map.of(), List.of(), List.of()
            );
        }

        List<ArchitectureComponentEntity> entities = architectureComponentRepository
                .findByAnalysisRunIdOrderByFileCountDescComponentNameAsc(run.getId());
        List<ArchitectureComponentSummaryDto> components = entities.stream()
                .map(this::toComponentSummaryDto)
                .toList();

        int totalModules = components.stream().mapToInt(ArchitectureComponentSummaryDto::moduleCount).sum();
        int totalFiles = components.stream().mapToInt(ArchitectureComponentSummaryDto::fileCount).sum();

        Map<String, Integer> classificationCounts = new TreeMap<>();
        Map<String, List<String>> componentGraph = new LinkedHashMap<>();
        for (ArchitectureComponentSummaryDto comp : components) {
            classificationCounts.merge(comp.componentType(), 1, Integer::sum);
            componentGraph.put(comp.componentName(), comp.dependsOnComponents());
        }

        List<List<String>> circularComponentGroups = findCircularGroups(componentGraph);

        return new ArchitectureOverviewResponse(
                repositoryId,
                run.getId(),
                run.getArchitectureStatus(),
                run.getDependencyStatus(),
                components.size(),
                totalModules,
                totalFiles,
                run.getTotalInternalDependencies(),
                run.getTotalExternalDependencies(),
                run.getTotalUnresolvedDependencies(),
                run.getTotalFunctionCalls(),
                run.getCircularDependencyCount(),
                classificationCounts,
                circularComponentGroups,
                components
        );
    }

    @Transactional(readOnly = true)
    public List<ArchitectureComponentSummaryDto> listComponents(UUID repositoryId) {
        requireRepoExists(repositoryId);
        AnalysisRunEntity run = latestRunOrNull(repositoryId);
        if (run == null) {
            return List.of();
        }
        return architectureComponentRepository
                .findByAnalysisRunIdOrderByFileCountDescComponentNameAsc(run.getId())
                .stream()
                .map(this::toComponentSummaryDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public ArchitectureComponentDetailResponse getComponentDetails(UUID repositoryId, UUID componentId) {
        requireRepoExists(repositoryId);
        ArchitectureComponentEntity entity = architectureComponentRepository
                .findByIdAndRepositoryId(componentId, repositoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Component not found: " + componentId));

        List<ComponentFileMappingEntity> mappings = componentFileMappingRepository
                .findByComponentIdOrderByFilePathAsc(entity.getId());
        Map<UUID, String> fileLanguages = new HashMap<>();
        for (SourceFileEntity sf : sourceFileRepository.findByAnalysisRunIdOrderByFilePathAsc(entity.getAnalysisRunId())) {
            fileLanguages.put(sf.getId(), sf.getLanguage());
        }

        Map<String, List<ArchitectureComponentDetailResponse.ComponentFileRefDto>> byModule = new LinkedHashMap<>();
        List<ArchitectureComponentDetailResponse.ComponentFileRefDto> files = new ArrayList<>(mappings.size());
        for (ComponentFileMappingEntity mapping : mappings) {
            ArchitectureComponentDetailResponse.ComponentFileRefDto fileRef =
                    new ArchitectureComponentDetailResponse.ComponentFileRefDto(
                            mapping.getSourceFileId(),
                            mapping.getFilePath(),
                            mapping.getModuleName(),
                            fileLanguages.getOrDefault(mapping.getSourceFileId(), "Unknown")
                    );
            files.add(fileRef);
            byModule.computeIfAbsent(mapping.getModuleName(), ignored -> new ArrayList<>()).add(fileRef);
        }

        List<ArchitectureComponentDetailResponse.ComponentModuleDto> modules = byModule.entrySet().stream()
                .map(entry -> new ArchitectureComponentDetailResponse.ComponentModuleDto(entry.getKey(), entry.getValue()))
                .toList();

        ComponentMetadata meta = parseComponentMetadata(entity.getModulesJson());
        List<String> evidence = parseStringList(entity.getEvidenceJson());

        return new ArchitectureComponentDetailResponse(
                repositoryId,
                entity.getAnalysisRunId(),
                entity.getId(),
                entity.getComponentName(),
                entity.getComponentType(),
                entity.getConfidence(),
                evidence,
                modules,
                files,
                meta.dependsOnComponents(),
                meta.dependedOnByComponents(),
                entity.getFanIn(),
                entity.getFanOut(),
                entity.getInternalDependencyCount(),
                entity.getExternalDependencyCount(),
                entity.getUnresolvedDependencyCount(),
                entity.getCouplingBetweenComponents(),
                entity.getStructuralCentrality(),
                entity.isCircular()
        );
    }

    @Transactional(readOnly = true)
    public DependencyListResponse getDependencies(UUID repositoryId, String language, String resolutionStatus) {
        requireRepoExists(repositoryId);
        AnalysisRunEntity run = latestRunOrNull(repositoryId);
        if (run == null) {
            return new DependencyListResponse(repositoryId, null, 0, 0, 0, 0, List.of());
        }

        List<DependencyEdgeDto> allEdges = dependencyEdgeRepository
                .findByAnalysisRunIdOrderBySourceFilePathAscLineNumberAsc(run.getId())
                .stream()
                .filter(edge -> matchesFilter(edge.getLanguage(), language))
                .filter(edge -> matchesFilter(edge.getResolutionStatus(), resolutionStatus))
                .map(this::toDependencyEdgeDto)
                .toList();

        int internalCount = (int) allEdges.stream().filter(e -> "INTERNAL".equals(e.resolutionStatus())).count();
        int externalCount = (int) allEdges.stream().filter(e -> "EXTERNAL".equals(e.resolutionStatus())).count();
        int unresolvedCount = (int) allEdges.stream().filter(e -> "UNRESOLVED".equals(e.resolutionStatus())).count();

        return new DependencyListResponse(
                repositoryId,
                run.getId(),
                allEdges.size(),
                internalCount,
                externalCount,
                unresolvedCount,
                allEdges
        );
    }

    @Transactional(readOnly = true)
    public DependencyGraphResponse getDependencyGraph(UUID repositoryId, String language, String relationshipType) {
        requireRepoExists(repositoryId);
        AnalysisRunEntity run = latestRunOrNull(repositoryId);
        if (run == null) {
            return new DependencyGraphResponse(repositoryId, null, List.of(), List.of(), List.of(), List.of());
        }

        UUID runId = run.getId();
        List<SourceFileEntity> sourceFiles = sourceFileRepository.findByAnalysisRunIdOrderByFilePathAsc(runId);
        List<DependencyEdgeEntity> depEdges = dependencyEdgeRepository
                .findByAnalysisRunIdOrderBySourceFilePathAscLineNumberAsc(runId);
        List<FunctionCallEdgeEntity> callEdges = functionCallEdgeRepository
                .findByAnalysisRunIdOrderByCallerFilePathAscLineNumberAsc(runId);
        List<DependencyMetricEntity> metrics = dependencyMetricRepository
                .findByAnalysisRunIdOrderByStructuralCentralityDescFilePathAsc(runId);
        List<ComponentFileMappingEntity> mappings = componentFileMappingRepository
                .findByAnalysisRunIdOrderByFilePathAsc(runId);
        List<ArchitectureComponentEntity> components = architectureComponentRepository
                .findByAnalysisRunIdOrderByFileCountDescComponentNameAsc(runId);

        Map<UUID, String> componentNamesById = new HashMap<>();
        for (ArchitectureComponentEntity comp : components) {
            componentNamesById.put(comp.getId(), comp.getComponentName());
        }
        Map<String, String> fileToComponent = new HashMap<>();
        for (ComponentFileMappingEntity mapping : mappings) {
            fileToComponent.put(mapping.getFilePath(), componentNamesById.get(mapping.getComponentId()));
        }
        Map<String, DependencyMetricEntity> metricByPath = new HashMap<>();
        for (DependencyMetricEntity metric : metrics) {
            metricByPath.put(metric.getFilePath(), metric);
        }
        Map<String, SourceFileEntity> fileByPath = new LinkedHashMap<>();
        for (SourceFileEntity sf : sourceFiles) {
            fileByPath.put(sf.getFilePath(), sf);
        }

        String relFilter = relationshipType != null ? relationshipType.trim().toUpperCase(Locale.ROOT) : "";
        boolean includeImports = relFilter.isEmpty() || "ALL".equals(relFilter) || "IMPORT".equals(relFilter);
        boolean includeCalls = relFilter.isEmpty() || "ALL".equals(relFilter) || "FUNCTION_CALL".equals(relFilter);

        List<DependencyGraphResponse.GraphEdgeDto> graphEdges = new ArrayList<>();
        Set<String> includedNodeIds = new LinkedHashSet<>();
        Map<String, String> externalLabels = new LinkedHashMap<>();
        Map<String, List<String>> sccAdjacency = new LinkedHashMap<>();

        if (includeImports) {
            int idx = 0;
            for (DependencyEdgeEntity edge : depEdges) {
                if (!matchesFilter(edge.getLanguage(), language)) {
                    continue;
                }
                if ("UNRESOLVED".equals(edge.getResolutionStatus())) {
                    continue;
                }
                String sourceNode = "file:" + edge.getSourceFilePath();
                String targetNode;
                if ("INTERNAL".equals(edge.getResolutionStatus()) && edge.getTargetFileId() != null) {
                    targetNode = "file:" + edge.getTargetIdentifier();
                    sccAdjacency.computeIfAbsent(edge.getSourceFilePath(), ignored -> new ArrayList<>())
                            .add(edge.getTargetIdentifier());
                } else {
                    targetNode = "ext:" + edge.getTargetIdentifier();
                    externalLabels.putIfAbsent(targetNode, edge.getTargetIdentifier());
                }
                includedNodeIds.add(sourceNode);
                includedNodeIds.add(targetNode);
                graphEdges.add(new DependencyGraphResponse.GraphEdgeDto(
                        "imp:" + (++idx),
                        sourceNode,
                        targetNode,
                        "IMPORT",
                        edge.getResolutionStatus(),
                        edge.getLanguage(),
                        edge.getImportedSymbol().isBlank() ? edge.getTargetIdentifier() : edge.getImportedSymbol(),
                        edge.getConfidence()
                ));
            }
        }

        if (includeCalls) {
            Set<String> seenCallPairs = new HashSet<>();
            int idx = 0;
            for (FunctionCallEdgeEntity call : callEdges) {
                SourceFileEntity callerSf = fileByPath.get(call.getCallerFilePath());
                String callerLang = callerSf != null ? callerSf.getLanguage() : null;
                if (!matchesFilter(callerLang, language)) {
                    continue;
                }
                if (!"RESOLVED_CROSS_FILE".equals(call.getResolutionStatus()) || call.getCalleeFilePath() == null) {
                    continue;
                }
                if (!seenCallPairs.add(call.getCallerFilePath() + "->" + call.getCalleeFilePath())) {
                    continue;
                }
                String sourceNode = "file:" + call.getCallerFilePath();
                String targetNode = "file:" + call.getCalleeFilePath();
                includedNodeIds.add(sourceNode);
                includedNodeIds.add(targetNode);
                sccAdjacency.computeIfAbsent(call.getCallerFilePath(), ignored -> new ArrayList<>())
                        .add(call.getCalleeFilePath());
                graphEdges.add(new DependencyGraphResponse.GraphEdgeDto(
                        "call:" + (++idx),
                        sourceNode,
                        targetNode,
                        "FUNCTION_CALL",
                        call.getResolutionStatus(),
                        callerLang,
                        call.getCalleeFunction(),
                        call.getConfidence()
                ));
            }
        }

        boolean hasRelFilter = !relFilter.isEmpty() && !"ALL".equals(relFilter);
        List<DependencyGraphResponse.GraphNodeDto> graphNodes = new ArrayList<>();
        for (SourceFileEntity sf : sourceFiles) {
            String nodeId = "file:" + sf.getFilePath();
            boolean langMatches = matchesFilter(sf.getLanguage(), language);
            boolean endpointReferenced = includedNodeIds.contains(nodeId);
            if ((!hasRelFilter && langMatches) || endpointReferenced || (langMatches && graphEdges.isEmpty())) {
                DependencyMetricEntity m = metricByPath.get(sf.getFilePath());
                graphNodes.add(new DependencyGraphResponse.GraphNodeDto(
                        nodeId,
                        sf.getId(),
                        sf.getFilePath(),
                        "FILE",
                        sf.getLanguage(),
                        fileToComponent.get(sf.getFilePath()),
                        m != null ? m.getInDegree() : 0,
                        m != null ? m.getOutDegree() : 0,
                        m != null ? m.getFanIn() : 0,
                        m != null ? m.getFanOut() : 0,
                        m != null && m.isCircular()
                ));
            }
        }

        for (Map.Entry<String, String> ext : externalLabels.entrySet()) {
            graphNodes.add(new DependencyGraphResponse.GraphNodeDto(
                    ext.getKey(),
                    null,
                    ext.getValue(),
                    "EXTERNAL_PACKAGE",
                    null,
                    "External Dependencies",
                    0, 0, 0, 0,
                    false
            ));
        }

        List<List<String>> sccs = tarjanSccs(sccAdjacency);
        List<List<String>> circularGroups = sccs.stream()
                .filter(comp -> comp.size() >= 2 || (comp.size() == 1
                        && sccAdjacency.getOrDefault(comp.get(0), List.of()).contains(comp.get(0))))
                .toList();

        return new DependencyGraphResponse(
                repositoryId,
                runId,
                graphNodes,
                graphEdges,
                sccs,
                circularGroups
        );
    }

    @Transactional(readOnly = true)
    public FileDependencyDetailsResponse getFileDependencies(UUID repositoryId, UUID fileId) {
        requireRepoExists(repositoryId);
        SourceFileEntity file = sourceFileRepository
                .findByIdAndRepositoryId(fileId, repositoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Source file not found: " + fileId));

        UUID runId = file.getAnalysisRunId();

        List<DependencyEdgeDto> outgoingDeps = dependencyEdgeRepository
                .findByAnalysisRunIdAndSourceFileIdOrderByLineNumberAsc(runId, fileId)
                .stream()
                .map(this::toDependencyEdgeDto)
                .toList();
        List<DependencyEdgeDto> incomingDeps = dependencyEdgeRepository
                .findByAnalysisRunIdAndTargetFileIdOrderBySourceFilePathAscLineNumberAsc(runId, fileId)
                .stream()
                .map(this::toDependencyEdgeDto)
                .toList();

        List<FunctionCallDto> outgoingCalls = functionCallEdgeRepository
                .findByAnalysisRunIdAndCallerFileIdOrderByLineNumberAsc(runId, fileId)
                .stream()
                .map(this::toFunctionCallDto)
                .toList();
        List<FunctionCallDto> incomingCalls = functionCallEdgeRepository
                .findByAnalysisRunIdAndCalleeFileIdOrderByCallerFilePathAscLineNumberAsc(runId, fileId)
                .stream()
                .map(this::toFunctionCallDto)
                .toList();

        List<UnresolvedDependencyItemDto> unresolvedDeps = unresolvedDependencyRepository
                .findByAnalysisRunIdAndSourceFileIdOrderByLineNumberAsc(runId, fileId)
                .stream()
                .map(this::toUnresolvedDependencyDto)
                .toList();
        List<UnresolvedCallItemDto> unresolvedCalls = unresolvedFunctionCallRepository
                .findByAnalysisRunIdAndCallerFileIdOrderByLineNumberAsc(runId, fileId)
                .stream()
                .map(this::toUnresolvedCallDto)
                .toList();

        DependencyMetricItemDto metricDto = dependencyMetricRepository
                .findByAnalysisRunIdAndSourceFileId(runId, fileId)
                .map(this::toMetricItemDto)
                .orElse(null);

        String componentName = null;
        String moduleName = null;
        for (ComponentFileMappingEntity mapping : componentFileMappingRepository.findByAnalysisRunIdOrderByFilePathAsc(runId)) {
            if (fileId.equals(mapping.getSourceFileId())) {
                moduleName = mapping.getModuleName();
                componentName = architectureComponentRepository.findById(mapping.getComponentId())
                        .map(ArchitectureComponentEntity::getComponentName)
                        .orElse(null);
                break;
            }
        }

        return new FileDependencyDetailsResponse(
                repositoryId,
                runId,
                file.getId(),
                file.getFilePath(),
                file.getLanguage(),
                componentName,
                moduleName,
                outgoingDeps,
                incomingDeps,
                outgoingCalls,
                incomingCalls,
                unresolvedDeps,
                unresolvedCalls,
                metricDto
        );
    }

    @Transactional(readOnly = true)
    public FunctionCallsResponse getFunctionCalls(UUID repositoryId, String resolutionStatus) {
        requireRepoExists(repositoryId);
        AnalysisRunEntity run = latestRunOrNull(repositoryId);
        if (run == null) {
            return new FunctionCallsResponse(repositoryId, null, 0, 0, 0, 0, 0, List.of(), List.of());
        }

        List<FunctionCallDto> calls = functionCallEdgeRepository
                .findByAnalysisRunIdOrderByCallerFilePathAscLineNumberAsc(run.getId())
                .stream()
                .filter(call -> matchesFilter(call.getResolutionStatus(), resolutionStatus))
                .map(this::toFunctionCallDto)
                .toList();

        List<UnresolvedCallItemDto> unresolvedCalls = (resolutionStatus == null
                || resolutionStatus.isBlank()
                || "UNRESOLVED".equalsIgnoreCase(resolutionStatus))
                ? unresolvedFunctionCallRepository
                        .findByAnalysisRunIdOrderByCallerFilePathAscLineNumberAsc(run.getId())
                        .stream()
                        .map(this::toUnresolvedCallDto)
                        .toList()
                : List.of();

        int sameFile = (int) calls.stream().filter(c -> "RESOLVED_SAME_FILE".equals(c.resolutionStatus())).count();
        int crossFile = (int) calls.stream().filter(c -> "RESOLVED_CROSS_FILE".equals(c.resolutionStatus())).count();
        int external = (int) calls.stream().filter(c -> "EXTERNAL".equals(c.resolutionStatus())).count();

        return new FunctionCallsResponse(
                repositoryId,
                run.getId(),
                calls.size(),
                unresolvedCalls.size(),
                sameFile,
                crossFile,
                external,
                calls,
                unresolvedCalls
        );
    }

    @Transactional(readOnly = true)
    public DependencyMetricsResponse getDependencyMetrics(UUID repositoryId) {
        requireRepoExists(repositoryId);
        AnalysisRunEntity run = latestRunOrNull(repositoryId);
        if (run == null) {
            return new DependencyMetricsResponse(repositoryId, null, 0, 0, List.of(), List.of(), List.of());
        }

        UUID runId = run.getId();
        List<DependencyMetricItemDto> fileMetrics = dependencyMetricRepository
                .findByAnalysisRunIdOrderByStructuralCentralityDescFilePathAsc(runId)
                .stream()
                .map(this::toMetricItemDto)
                .toList();

        List<ArchitectureComponentSummaryDto> componentMetrics = architectureComponentRepository
                .findByAnalysisRunIdOrderByFileCountDescComponentNameAsc(runId)
                .stream()
                .map(this::toComponentSummaryDto)
                .toList();

        Map<Integer, List<String>> filesByScc = new TreeMap<>();
        int circularCount = 0;
        for (DependencyMetricItemDto m : fileMetrics) {
            if (m.circular()) {
                circularCount++;
                filesByScc.computeIfAbsent(m.sccId(), ignored -> new ArrayList<>()).add(m.filePath());
            }
        }
        Set<Integer> distinctSccs = new HashSet<>();
        for (DependencyMetricItemDto m : fileMetrics) {
            distinctSccs.add(m.sccId());
        }

        return new DependencyMetricsResponse(
                repositoryId,
                runId,
                circularCount,
                distinctSccs.size(),
                new ArrayList<>(filesByScc.values()),
                fileMetrics,
                componentMetrics
        );
    }

    @Transactional(readOnly = true)
    public UnresolvedDependenciesResponse getUnresolvedDependencies(UUID repositoryId) {
        requireRepoExists(repositoryId);
        AnalysisRunEntity run = latestRunOrNull(repositoryId);
        if (run == null) {
            return new UnresolvedDependenciesResponse(repositoryId, null, 0, 0, List.of(), List.of());
        }

        List<UnresolvedDependencyItemDto> unresolvedDeps = unresolvedDependencyRepository
                .findByAnalysisRunIdOrderBySourceFilePathAscLineNumberAsc(run.getId())
                .stream()
                .map(this::toUnresolvedDependencyDto)
                .toList();
        List<UnresolvedCallItemDto> unresolvedCalls = unresolvedFunctionCallRepository
                .findByAnalysisRunIdOrderByCallerFilePathAscLineNumberAsc(run.getId())
                .stream()
                .map(this::toUnresolvedCallDto)
                .toList();

        return new UnresolvedDependenciesResponse(
                repositoryId,
                run.getId(),
                unresolvedDeps.size(),
                unresolvedCalls.size(),
                unresolvedDeps,
                unresolvedCalls
        );
    }

    private void requireRepoExists(UUID repositoryId) {
        if (!repositoryRepository.existsById(repositoryId)) {
            throw new ResourceNotFoundException("Repository not found: " + repositoryId);
        }
    }

    private AnalysisRunEntity latestRunOrNull(UUID repositoryId) {
        return analysisRunRepository.findTopByRepositoryIdOrderByStartedAtDesc(repositoryId).orElse(null);
    }

    private boolean matchesFilter(String actual, String filter) {
        if (filter == null || filter.isBlank() || "ALL".equalsIgnoreCase(filter.trim())) {
            return true;
        }
        return actual != null && actual.equalsIgnoreCase(filter.trim());
    }

    private ArchitectureComponentSummaryDto toComponentSummaryDto(ArchitectureComponentEntity entity) {
        ComponentMetadata meta = parseComponentMetadata(entity.getModulesJson());
        List<String> evidence = parseStringList(entity.getEvidenceJson());
        return new ArchitectureComponentSummaryDto(
                entity.getId(),
                entity.getComponentName(),
                entity.getComponentType(),
                entity.getConfidence(),
                evidence,
                meta.modules().size(),
                entity.getFileCount(),
                meta.dependsOnComponents(),
                meta.dependedOnByComponents(),
                entity.getFanIn(),
                entity.getFanOut(),
                entity.getInternalDependencyCount(),
                entity.getExternalDependencyCount(),
                entity.getUnresolvedDependencyCount(),
                entity.getCouplingBetweenComponents(),
                entity.getStructuralCentrality(),
                entity.isCircular()
        );
    }

    private DependencyEdgeDto toDependencyEdgeDto(DependencyEdgeEntity entity) {
        return new DependencyEdgeDto(
                entity.getId(),
                entity.getSourceFileId(),
                entity.getSourceFilePath(),
                entity.getTargetFileId(),
                entity.getTargetIdentifier(),
                entity.getImportedSymbol(),
                entity.getRawStatement(),
                entity.getLanguage(),
                entity.getDependencyType(),
                entity.getResolutionStatus(),
                entity.getConfidence(),
                entity.getEvidence(),
                entity.getLineNumber()
        );
    }

    private FunctionCallDto toFunctionCallDto(FunctionCallEdgeEntity entity) {
        return new FunctionCallDto(
                entity.getId(),
                entity.getCallerFileId(),
                entity.getCallerFilePath(),
                entity.getCallerFunction(),
                entity.getCalleeFileId(),
                entity.getCalleeFilePath(),
                entity.getCalleeFunction(),
                entity.getCallType(),
                entity.getResolutionStatus(),
                entity.getConfidence(),
                entity.getEvidence(),
                entity.getLineNumber(),
                entity.getCallCount()
        );
    }

    private UnresolvedDependencyItemDto toUnresolvedDependencyDto(UnresolvedDependencyEntity entity) {
        return new UnresolvedDependencyItemDto(
                entity.getId(),
                entity.getSourceFileId(),
                entity.getSourceFilePath(),
                entity.getSourceModule(),
                entity.getImportedSymbol(),
                entity.getRawStatement(),
                entity.getLanguage(),
                entity.getDependencyType(),
                entity.getReason(),
                entity.getLineNumber()
        );
    }

    private UnresolvedCallItemDto toUnresolvedCallDto(UnresolvedFunctionCallEntity entity) {
        return new UnresolvedCallItemDto(
                entity.getId(),
                entity.getCallerFileId(),
                entity.getCallerFilePath(),
                entity.getCallerFunction(),
                entity.getCalleeExpression(),
                entity.getCallType(),
                entity.getReason(),
                entity.getLineNumber()
        );
    }

    private DependencyMetricItemDto toMetricItemDto(DependencyMetricEntity entity) {
        return new DependencyMetricItemDto(
                entity.getId(),
                entity.getSourceFileId(),
                entity.getFilePath(),
                entity.getLanguage(),
                entity.getInDegree(),
                entity.getOutDegree(),
                entity.getFanIn(),
                entity.getFanOut(),
                entity.getInternalDependencyCount(),
                entity.getExternalDependencyCount(),
                entity.getUnresolvedDependencyCount(),
                entity.getDependencyDepth(),
                entity.getDependencyConcentration(),
                entity.getStructuralCentrality(),
                entity.getSccId(),
                entity.isCircular()
        );
    }

    private List<String> parseStringList(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception ex) {
            return List.of();
        }
    }

    private ComponentMetadata parseComponentMetadata(String json) {
        if (json == null || json.isBlank()) {
            return new ComponentMetadata(List.of(), List.of(), List.of());
        }
        try {
            JsonNode root = objectMapper.readTree(json);
            if (root.isArray()) {
                List<AnalysisEngineResponse.ArchitectureModulePayload> modules =
                        objectMapper.convertValue(root, new TypeReference<>() {});
                return new ComponentMetadata(modules, List.of(), List.of());
            }
            List<AnalysisEngineResponse.ArchitectureModulePayload> modules = root.has("modules")
                    ? objectMapper.convertValue(root.get("modules"), new TypeReference<>() {})
                    : List.of();
            List<String> dependsOn = root.has("dependsOnComponents")
                    ? objectMapper.convertValue(root.get("dependsOnComponents"), new TypeReference<>() {})
                    : List.of();
            List<String> dependedOnBy = root.has("dependedOnByComponents")
                    ? objectMapper.convertValue(root.get("dependedOnByComponents"), new TypeReference<>() {})
                    : List.of();
            return new ComponentMetadata(modules, dependsOn, dependedOnBy);
        } catch (Exception ex) {
            return new ComponentMetadata(List.of(), List.of(), List.of());
        }
    }

    private List<List<String>> findCircularGroups(Map<String, List<String>> adjacency) {
        return tarjanSccs(adjacency).stream()
                .filter(comp -> comp.size() >= 2 || (comp.size() == 1
                        && adjacency.getOrDefault(comp.get(0), List.of()).contains(comp.get(0))))
                .toList();
    }

    private List<List<String>> tarjanSccs(Map<String, List<String>> adjacency) {
        Set<String> allNodes = new LinkedHashSet<>(adjacency.keySet());
        for (List<String> targets : adjacency.values()) {
            allNodes.addAll(targets);
        }
        List<String> sortedNodes = new ArrayList<>(allNodes);
        Collections.sort(sortedNodes);

        Map<String, Integer> indices = new HashMap<>();
        Map<String, Integer> lowlinks = new HashMap<>();
        Set<String> onStack = new HashSet<>();
        Deque<String> stack = new ArrayDeque<>();
        List<List<String>> result = new ArrayList<>();
        int[] counter = {0};

        for (String node : sortedNodes) {
            if (!indices.containsKey(node)) {
                strongConnect(node, adjacency, indices, lowlinks, onStack, stack, result, counter);
            }
        }
        result.sort(Comparator.comparing(list -> list.isEmpty() ? "" : list.get(0)));
        return result;
    }

    private void strongConnect(
            String node,
            Map<String, List<String>> adjacency,
            Map<String, Integer> indices,
            Map<String, Integer> lowlinks,
            Set<String> onStack,
            Deque<String> stack,
            List<List<String>> result,
            int[] counter
    ) {
        indices.put(node, counter[0]);
        lowlinks.put(node, counter[0]);
        counter[0]++;
        stack.push(node);
        onStack.add(node);

        for (String target : adjacency.getOrDefault(node, List.of())) {
            if (!indices.containsKey(target)) {
                strongConnect(target, adjacency, indices, lowlinks, onStack, stack, result, counter);
                lowlinks.put(node, Math.min(lowlinks.get(node), lowlinks.get(target)));
            } else if (onStack.contains(target)) {
                lowlinks.put(node, Math.min(lowlinks.get(node), indices.get(target)));
            }
        }

        if (lowlinks.get(node).equals(indices.get(node))) {
            List<String> component = new ArrayList<>();
            while (true) {
                String w = stack.pop();
                onStack.remove(w);
                component.add(w);
                if (w.equals(node)) {
                    break;
                }
            }
            Collections.sort(component);
            result.add(component);
        }
    }

    private record ComponentMetadata(
            List<AnalysisEngineResponse.ArchitectureModulePayload> modules,
            List<String> dependsOnComponents,
            List<String> dependedOnByComponents
    ) {
    }
}
