package com.codemri.api.service;

import com.codemri.api.dto.AnalysisEngineResponse;
import com.codemri.api.entity.ArchitectureComponentEntity;
import com.codemri.api.entity.ComponentFileMappingEntity;
import com.codemri.api.entity.DependencyEdgeEntity;
import com.codemri.api.entity.DependencyMetricEntity;
import com.codemri.api.entity.FunctionCallEdgeEntity;
import com.codemri.api.entity.UnresolvedDependencyEntity;
import com.codemri.api.entity.UnresolvedFunctionCallEntity;
import com.codemri.api.repository.ArchitectureComponentRepository;
import com.codemri.api.repository.ComponentFileMappingRepository;
import com.codemri.api.repository.DependencyEdgeRepository;
import com.codemri.api.repository.DependencyMetricRepository;
import com.codemri.api.repository.FunctionCallEdgeRepository;
import com.codemri.api.repository.UnresolvedDependencyRepository;
import com.codemri.api.repository.UnresolvedFunctionCallRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class Phase3PersistenceService {

    private static final Logger log = LoggerFactory.getLogger(Phase3PersistenceService.class);

    private final DependencyEdgeRepository dependencyEdgeRepository;
    private final UnresolvedDependencyRepository unresolvedDependencyRepository;
    private final FunctionCallEdgeRepository functionCallEdgeRepository;
    private final UnresolvedFunctionCallRepository unresolvedFunctionCallRepository;
    private final ArchitectureComponentRepository architectureComponentRepository;
    private final ComponentFileMappingRepository componentFileMappingRepository;
    private final DependencyMetricRepository dependencyMetricRepository;
    private final ObjectMapper objectMapper;

    public Phase3PersistenceService(
            DependencyEdgeRepository dependencyEdgeRepository,
            UnresolvedDependencyRepository unresolvedDependencyRepository,
            FunctionCallEdgeRepository functionCallEdgeRepository,
            UnresolvedFunctionCallRepository unresolvedFunctionCallRepository,
            ArchitectureComponentRepository architectureComponentRepository,
            ComponentFileMappingRepository componentFileMappingRepository,
            DependencyMetricRepository dependencyMetricRepository,
            ObjectMapper objectMapper
    ) {
        this.dependencyEdgeRepository = dependencyEdgeRepository;
        this.unresolvedDependencyRepository = unresolvedDependencyRepository;
        this.functionCallEdgeRepository = functionCallEdgeRepository;
        this.unresolvedFunctionCallRepository = unresolvedFunctionCallRepository;
        this.architectureComponentRepository = architectureComponentRepository;
        this.componentFileMappingRepository = componentFileMappingRepository;
        this.dependencyMetricRepository = dependencyMetricRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void persistPhase3Results(
            UUID repositoryId,
            UUID runId,
            Map<String, UUID> fileIdsByPath,
            AnalysisEngineResponse.DependencyResultPayload dependencies,
            AnalysisEngineResponse.ArchitectureResultPayload architecture
    ) {
        if (dependencies != null) {
            persistDependencyEdges(repositoryId, runId, fileIdsByPath, dependencies.dependencyEdges());
            persistUnresolvedDependencies(repositoryId, runId, fileIdsByPath, dependencies.unresolvedDependencies());
            persistFunctionCalls(repositoryId, runId, fileIdsByPath, dependencies.functionCalls());
            persistUnresolvedCalls(repositoryId, runId, fileIdsByPath, dependencies.unresolvedCalls());
            persistFileMetrics(repositoryId, runId, fileIdsByPath, dependencies.fileMetrics());
        }

        if (architecture != null && architecture.components() != null && !architecture.components().isEmpty()) {
            persistArchitectureComponents(
                    repositoryId,
                    runId,
                    fileIdsByPath,
                    architecture.components(),
                    architecture.fileToModule()
            );
        }
    }

    private void persistDependencyEdges(
            UUID repositoryId,
            UUID runId,
            Map<String, UUID> fileIdsByPath,
            List<AnalysisEngineResponse.DependencyEdgePayload> edges
    ) {
        if (edges == null || edges.isEmpty()) {
            return;
        }
        Set<String> seenKeys = new HashSet<>();
        List<DependencyEdgeEntity> batch = new ArrayList<>();
        for (AnalysisEngineResponse.DependencyEdgePayload edge : edges) {
            String sourcePath = truncate(edge.sourceFile(), 1024);
            UUID sourceFileId = fileIdsByPath.get(edge.sourceFile());
            if (sourceFileId == null || sourcePath == null) {
                continue;
            }
            String targetIdentifier = truncate(nonNull(edge.targetIdentifier()), 1024);
            String importedSymbol = truncate(nonNull(edge.importedSymbol()), 512);
            String dependencyType = truncate(nonNull(edge.dependencyType()), 32);
            String resolutionStatus = truncate(nonNull(edge.resolutionStatus()), 32);
            String uniqueKey = String.join("|", sourcePath, targetIdentifier, importedSymbol, dependencyType, resolutionStatus);
            if (!seenKeys.add(uniqueKey)) {
                continue;
            }

            DependencyEdgeEntity entity = new DependencyEdgeEntity();
            entity.setRepositoryId(repositoryId);
            entity.setAnalysisRunId(runId);
            entity.setSourceFileId(sourceFileId);
            entity.setSourceFilePath(sourcePath);
            if (edge.targetFile() != null) {
                entity.setTargetFileId(fileIdsByPath.get(edge.targetFile()));
            }
            entity.setTargetIdentifier(targetIdentifier);
            entity.setImportedSymbol(importedSymbol);
            entity.setRawStatement(edge.rawStatement());
            entity.setLanguage(truncate(nonNull(edge.language()), 64));
            entity.setDependencyType(dependencyType);
            entity.setResolutionStatus(resolutionStatus);
            entity.setConfidence(edge.confidence());
            entity.setEvidence(edge.evidence());
            entity.setLineNumber(edge.lineNumber());
            batch.add(entity);
        }
        if (!batch.isEmpty()) {
            dependencyEdgeRepository.saveAll(batch);
        }
    }

    private void persistUnresolvedDependencies(
            UUID repositoryId,
            UUID runId,
            Map<String, UUID> fileIdsByPath,
            List<AnalysisEngineResponse.UnresolvedDependencyPayload> unresolved
    ) {
        if (unresolved == null || unresolved.isEmpty()) {
            return;
        }
        List<UnresolvedDependencyEntity> batch = new ArrayList<>();
        for (AnalysisEngineResponse.UnresolvedDependencyPayload item : unresolved) {
            UUID sourceFileId = fileIdsByPath.get(item.sourceFile());
            if (sourceFileId == null) {
                continue;
            }
            UnresolvedDependencyEntity entity = new UnresolvedDependencyEntity();
            entity.setRepositoryId(repositoryId);
            entity.setAnalysisRunId(runId);
            entity.setSourceFileId(sourceFileId);
            entity.setSourceFilePath(truncate(item.sourceFile(), 1024));
            entity.setSourceModule(truncate(nonNull(item.sourceModule()), 512));
            entity.setImportedSymbol(truncate(nonNull(item.importedSymbol()), 512));
            entity.setRawStatement(item.rawStatement());
            entity.setLanguage(truncate(nonNull(item.language()), 64));
            entity.setDependencyType(truncate(nonNull(item.dependencyType()), 32));
            entity.setReason(item.reason());
            entity.setLineNumber(item.lineNumber());
            batch.add(entity);
        }
        if (!batch.isEmpty()) {
            unresolvedDependencyRepository.saveAll(batch);
        }
    }

    private void persistFunctionCalls(
            UUID repositoryId,
            UUID runId,
            Map<String, UUID> fileIdsByPath,
            List<AnalysisEngineResponse.FunctionCallPayload> calls
    ) {
        if (calls == null || calls.isEmpty()) {
            return;
        }
        Map<String, FunctionCallEdgeEntity> deduplicated = new LinkedHashMap<>();
        for (AnalysisEngineResponse.FunctionCallPayload call : calls) {
            UUID callerFileId = fileIdsByPath.get(call.callerFile());
            if (callerFileId == null) {
                continue;
            }
            String callerPath = truncate(call.callerFile(), 1024);
            String callerFunction = truncate(nonNull(call.callerFunction()), 512);
            String calleeFunction = truncate(nonNull(call.calleeFunction()), 512);
            String callType = truncate(nonNull(call.callType()), 32);
            String resolutionStatus = truncate(nonNull(call.resolutionStatus()), 32);
            String key = String.join("|", callerPath, callerFunction, calleeFunction, callType, resolutionStatus);

            FunctionCallEdgeEntity existing = deduplicated.get(key);
            if (existing != null) {
                existing.setCallCount(existing.getCallCount() + Math.max(1, call.callCount()));
                continue;
            }

            FunctionCallEdgeEntity entity = new FunctionCallEdgeEntity();
            entity.setRepositoryId(repositoryId);
            entity.setAnalysisRunId(runId);
            entity.setCallerFileId(callerFileId);
            entity.setCallerFilePath(callerPath);
            entity.setCallerFunction(callerFunction);
            if (call.calleeFile() != null) {
                entity.setCalleeFileId(fileIdsByPath.get(call.calleeFile()));
                entity.setCalleeFilePath(truncate(call.calleeFile(), 1024));
            }
            entity.setCalleeFunction(calleeFunction);
            entity.setCallType(callType);
            entity.setResolutionStatus(resolutionStatus);
            entity.setConfidence(call.confidence());
            entity.setEvidence(call.evidence());
            entity.setLineNumber(call.lineNumber());
            entity.setCallCount(Math.max(1, call.callCount()));
            deduplicated.put(key, entity);
        }
        if (!deduplicated.isEmpty()) {
            functionCallEdgeRepository.saveAll(deduplicated.values());
        }
    }

    private void persistUnresolvedCalls(
            UUID repositoryId,
            UUID runId,
            Map<String, UUID> fileIdsByPath,
            List<AnalysisEngineResponse.UnresolvedCallPayload> unresolvedCalls
    ) {
        if (unresolvedCalls == null || unresolvedCalls.isEmpty()) {
            return;
        }
        List<UnresolvedFunctionCallEntity> batch = new ArrayList<>();
        for (AnalysisEngineResponse.UnresolvedCallPayload item : unresolvedCalls) {
            UUID callerFileId = fileIdsByPath.get(item.callerFile());
            if (callerFileId == null) {
                continue;
            }
            UnresolvedFunctionCallEntity entity = new UnresolvedFunctionCallEntity();
            entity.setRepositoryId(repositoryId);
            entity.setAnalysisRunId(runId);
            entity.setCallerFileId(callerFileId);
            entity.setCallerFilePath(truncate(item.callerFile(), 1024));
            entity.setCallerFunction(truncate(nonNull(item.callerFunction()), 512));
            entity.setCalleeExpression(truncate(nonNull(item.calleeExpression()), 512));
            entity.setCallType(truncate(nonNull(item.callType()), 32));
            entity.setReason(item.reason());
            entity.setLineNumber(item.lineNumber());
            batch.add(entity);
        }
        if (!batch.isEmpty()) {
            unresolvedFunctionCallRepository.saveAll(batch);
        }
    }

    private void persistFileMetrics(
            UUID repositoryId,
            UUID runId,
            Map<String, UUID> fileIdsByPath,
            List<AnalysisEngineResponse.FileDependencyMetricsPayload> metrics
    ) {
        if (metrics == null || metrics.isEmpty()) {
            return;
        }
        Set<String> seenPaths = new HashSet<>();
        List<DependencyMetricEntity> batch = new ArrayList<>();
        for (AnalysisEngineResponse.FileDependencyMetricsPayload metric : metrics) {
            UUID sourceFileId = fileIdsByPath.get(metric.filePath());
            String filePath = truncate(metric.filePath(), 1024);
            if (sourceFileId == null || filePath == null || !seenPaths.add(filePath)) {
                continue;
            }
            DependencyMetricEntity entity = new DependencyMetricEntity();
            entity.setRepositoryId(repositoryId);
            entity.setAnalysisRunId(runId);
            entity.setSourceFileId(sourceFileId);
            entity.setFilePath(filePath);
            entity.setLanguage(truncate(nonNull(metric.language()), 64));
            entity.setInDegree(metric.inDegree());
            entity.setOutDegree(metric.outDegree());
            entity.setFanIn(metric.fanIn());
            entity.setFanOut(metric.fanOut());
            entity.setInternalDependencyCount(metric.internalDependencyCount());
            entity.setExternalDependencyCount(metric.externalDependencyCount());
            entity.setUnresolvedDependencyCount(metric.unresolvedDependencyCount());
            entity.setDependencyDepth(metric.dependencyDepth());
            entity.setDependencyConcentration(metric.dependencyConcentration());
            entity.setStructuralCentrality(metric.structuralCentrality());
            entity.setSccId(metric.sccId());
            entity.setCircular(metric.isCircular());
            batch.add(entity);
        }
        if (!batch.isEmpty()) {
            dependencyMetricRepository.saveAll(batch);
        }
    }

    private void persistArchitectureComponents(
            UUID repositoryId,
            UUID runId,
            Map<String, UUID> fileIdsByPath,
            List<AnalysisEngineResponse.ArchitectureComponentPayload> components,
            Map<String, String> fileToModule
    ) {
        Set<String> seenComponentNames = new HashSet<>();
        Set<String> mappedFilePaths = new HashSet<>();
        List<ComponentFileMappingEntity> mappings = new ArrayList<>();

        for (AnalysisEngineResponse.ArchitectureComponentPayload comp : components) {
            String componentName = truncate(nonNull(comp.componentName()), 256);
            if (componentName.isEmpty() || !seenComponentNames.add(componentName)) {
                continue;
            }

            ArchitectureComponentEntity entity = new ArchitectureComponentEntity();
            entity.setRepositoryId(repositoryId);
            entity.setAnalysisRunId(runId);
            entity.setComponentName(componentName);
            entity.setComponentType(truncate(nonNull(comp.componentType()), 64));
            entity.setConfidence(comp.confidence());
            entity.setEvidenceJson(toJson(comp.supportingEvidence() != null ? comp.supportingEvidence() : List.of()));

            Map<String, Object> metadata = new HashMap<>();
            metadata.put("modules", comp.modules() != null ? comp.modules() : List.of());
            metadata.put("dependsOnComponents", comp.dependsOnComponents() != null ? comp.dependsOnComponents() : List.of());
            metadata.put("dependedOnByComponents", comp.dependedOnByComponents() != null ? comp.dependedOnByComponents() : List.of());
            entity.setModulesJson(toJson(metadata));

            List<String> files = comp.files() != null ? comp.files() : List.of();
            entity.setFileCount(files.size());
            entity.setFanIn(comp.fanIn());
            entity.setFanOut(comp.fanOut());
            entity.setInternalDependencyCount(comp.internalDependencyCount());
            entity.setExternalDependencyCount(comp.externalDependencyCount());
            entity.setUnresolvedDependencyCount(comp.unresolvedDependencyCount());
            entity.setCouplingBetweenComponents(comp.couplingBetweenComponents());
            entity.setStructuralCentrality(comp.structuralCentrality());
            entity.setCircular(comp.isCircular());

            ArchitectureComponentEntity savedComp = architectureComponentRepository.save(entity);

            for (String filePath : files) {
                String truncatedPath = truncate(filePath, 1024);
                UUID fileId = fileIdsByPath.get(filePath);
                if (fileId == null || truncatedPath == null || !mappedFilePaths.add(truncatedPath)) {
                    continue;
                }
                String moduleName = fileToModule != null ? fileToModule.getOrDefault(filePath, componentName) : componentName;
                ComponentFileMappingEntity mapping = new ComponentFileMappingEntity();
                mapping.setRepositoryId(repositoryId);
                mapping.setAnalysisRunId(runId);
                mapping.setComponentId(savedComp.getId());
                mapping.setSourceFileId(fileId);
                mapping.setFilePath(truncatedPath);
                mapping.setModuleName(truncate(nonNull(moduleName), 256));
                mappings.add(mapping);
            }
        }

        if (!mappings.isEmpty()) {
            componentFileMappingRepository.saveAll(mappings);
        }
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            log.warn("Failed to serialize Phase 3 metadata JSON: {}", ex.getMessage());
            return "{}";
        }
    }

    private String nonNull(String value) {
        return value != null ? value : "";
    }

    private String truncate(String value, int maxLen) {
        if (value == null || value.length() <= maxLen) {
            return value;
        }
        return value.substring(0, maxLen);
    }
}
