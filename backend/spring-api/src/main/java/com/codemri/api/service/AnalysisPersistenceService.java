package com.codemri.api.service;

import com.codemri.api.dto.AnalysisEngineResponse;
import com.codemri.api.entity.AnalysisRunEntity;
import com.codemri.api.entity.CoChangeRelationshipEntity;
import com.codemri.api.entity.CodeElementEntity;
import com.codemri.api.entity.CommitEntity;
import com.codemri.api.entity.CommitFileEntity;
import com.codemri.api.entity.ContributorEntity;
import com.codemri.api.entity.FileExportEntity;
import com.codemri.api.entity.FileImportEntity;
import com.codemri.api.entity.SourceFileEntity;
import com.codemri.api.repository.AnalysisRunRepository;
import com.codemri.api.repository.CoChangeRelationshipRepository;
import com.codemri.api.repository.CodeElementRepository;
import com.codemri.api.repository.CommitRepository;
import com.codemri.api.repository.CommitFileRepository;
import com.codemri.api.repository.ContributorRepository;
import com.codemri.api.repository.FileExportRepository;
import com.codemri.api.repository.FileImportRepository;
import com.codemri.api.repository.SourceFileRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class AnalysisPersistenceService {

    private static final Logger log = LoggerFactory.getLogger(AnalysisPersistenceService.class);

    private final AnalysisRunRepository analysisRunRepository;
    private final SourceFileRepository sourceFileRepository;
    private final CodeElementRepository codeElementRepository;
    private final FileImportRepository fileImportRepository;
    private final FileExportRepository fileExportRepository;
    private final ContributorRepository contributorRepository;
    private final CommitRepository commitRepository;
    private final CommitFileRepository commitFileRepository;
    private final CoChangeRelationshipRepository coChangeRelationshipRepository;
    private final Phase3PersistenceService phase3PersistenceService;
    private final ObjectMapper objectMapper;

    public AnalysisPersistenceService(
            AnalysisRunRepository analysisRunRepository,
            SourceFileRepository sourceFileRepository,
            CodeElementRepository codeElementRepository,
            FileImportRepository fileImportRepository,
            FileExportRepository fileExportRepository,
            ContributorRepository contributorRepository,
            CommitRepository commitRepository,
            CommitFileRepository commitFileRepository,
            CoChangeRelationshipRepository coChangeRelationshipRepository,
            Phase3PersistenceService phase3PersistenceService,
            ObjectMapper objectMapper
    ) {
        this.analysisRunRepository = analysisRunRepository;
        this.sourceFileRepository = sourceFileRepository;
        this.codeElementRepository = codeElementRepository;
        this.fileImportRepository = fileImportRepository;
        this.fileExportRepository = fileExportRepository;
        this.contributorRepository = contributorRepository;
        this.commitRepository = commitRepository;
        this.commitFileRepository = commitFileRepository;
        this.coChangeRelationshipRepository = coChangeRelationshipRepository;
        this.phase3PersistenceService = phase3PersistenceService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public AnalysisRunEntity persistAnalysisResult(
            UUID repositoryId,
            Instant startedAt,
            AnalysisEngineResponse response
    ) {
        AnalysisEngineResponse.ParsingResultPayload parsing = response.parsing();
        AnalysisEngineResponse.MiningResultPayload mining = response.mining();
        AnalysisEngineResponse.DependencyResultPayload dependencies = response.dependencies();
        AnalysisEngineResponse.ArchitectureResultPayload architecture = response.architecture();

        AnalysisRunEntity run = new AnalysisRunEntity();
        run.setRepositoryId(repositoryId);
        run.setStatus(response.status());
        run.setParserStatus(parsing != null ? parsing.status() : "NOT_IMPLEMENTED");
        run.setMiningStatus(mining != null ? mining.status() : "NOT_IMPLEMENTED");
        run.setDependencyStatus(dependencies != null ? dependencies.status() : "NOT_IMPLEMENTED");
        run.setArchitectureStatus(architecture != null ? architecture.status() : "NOT_IMPLEMENTED");
        run.setStartedAt(startedAt != null ? startedAt : Instant.now());
        run.setCompletedAt(Instant.now());

        if (parsing != null && parsing.summary() != null) {
            AnalysisEngineResponse.ParsingSummaryPayload ps = parsing.summary();
            run.setTotalFilesScanned(ps.totalFilesScanned());
            run.setSupportedFilesParsed(ps.supportedFilesParsed());
            run.setUnsupportedFilesCount(ps.unsupportedFilesCount());
            run.setSkippedFilesCount(ps.skippedFilesCount());
            run.setSyntaxErrorFilesCount(ps.syntaxErrorFilesCount());
            run.setTotalLinesOfCode(ps.totalLinesOfCode());
            run.setTotalCommentLines(ps.totalCommentLines());
            run.setTotalClasses(ps.totalClasses());
            run.setTotalFunctions(ps.totalFunctions());
            run.setTotalImports(ps.totalImports());
            run.setTotalExports(ps.totalExports());
            run.setLanguageDistributionJson(serializeMap(ps.languageDistribution()));
            run.setUnsupportedLanguagesJson(serializeMap(ps.unsupportedLanguages()));
        }

        if (mining != null && mining.summary() != null) {
            AnalysisEngineResponse.MiningSummaryPayload ms = mining.summary();
            run.setHistoryDepthRequested(ms.historyDepthRequested());
            run.setShallowHistory(ms.isShallowHistory());
            run.setHistoryNote(ms.historyNote());
            run.setTotalCommitsAnalysed(ms.totalCommitsAnalysed());
            run.setUniqueContributorsCount(ms.uniqueContributors());
            run.setTotalCoChangePairs(ms.totalCoChangePairs());
        }

        if (dependencies != null && dependencies.summary() != null) {
            AnalysisEngineResponse.DependencySummaryPayload ds = dependencies.summary();
            run.setTotalInternalDependencies(ds.internalDependencies());
            run.setTotalExternalDependencies(ds.externalDependencies());
            run.setTotalUnresolvedDependencies(ds.unresolvedDependencies());
            run.setTotalFunctionCalls(ds.totalFunctionCalls());
            run.setTotalUnresolvedCalls(ds.unresolvedCalls());
            run.setCircularDependencyCount(ds.circularDependencyCount());
        }
        if (architecture != null && architecture.components() != null) {
            run.setTotalComponents(architecture.components().size());
        }

        List<String> errors = new ArrayList<>();
        if (parsing != null && parsing.errorMessage() != null && !parsing.errorMessage().isBlank()) {
            errors.add("Parser: " + parsing.errorMessage());
        }
        if (mining != null && mining.errorMessage() != null && !mining.errorMessage().isBlank()) {
            errors.add("Mining: " + mining.errorMessage());
        }
        if (dependencies != null && dependencies.errorMessage() != null && !dependencies.errorMessage().isBlank()) {
            errors.add("Dependencies: " + dependencies.errorMessage());
        }
        if (architecture != null && architecture.errorMessage() != null && !architecture.errorMessage().isBlank()) {
            errors.add("Architecture: " + architecture.errorMessage());
        }
        if (!errors.isEmpty()) {
            run.setErrorMessage(String.join("; ", errors));
        }

        AnalysisRunEntity savedRun = analysisRunRepository.save(run);
        UUID runId = savedRun.getId();

        Map<String, UUID> fileIdsByPath = new HashMap<>();
        if (parsing != null && parsing.files() != null && !parsing.files().isEmpty()) {
            fileIdsByPath = persistParsedFiles(repositoryId, runId, parsing.files());
        }

        if (mining != null) {
            Map<String, UUID> contributorIdByEmail = upsertContributors(
                    repositoryId, runId, mining.contributors()
            );
            upsertCommitsAndFiles(repositoryId, runId, mining.commits(), contributorIdByEmail);
            persistCoChanges(repositoryId, runId, mining.coChangeRelationships());
        }

        phase3PersistenceService.persistPhase3Results(
                repositoryId,
                runId,
                fileIdsByPath,
                dependencies,
                architecture
        );

        return savedRun;
    }

    private Map<String, UUID> persistParsedFiles(
            UUID repositoryId,
            UUID runId,
            List<AnalysisEngineResponse.ParsedFilePayload> files
    ) {
        Map<String, UUID> fileIdsByPath = new HashMap<>();
        List<FileImportEntity> importBatch = new ArrayList<>();
        List<FileExportEntity> exportBatch = new ArrayList<>();

        for (AnalysisEngineResponse.ParsedFilePayload filePayload : files) {
            SourceFileEntity fileEntity = new SourceFileEntity();
            fileEntity.setRepositoryId(repositoryId);
            fileEntity.setAnalysisRunId(runId);
            fileEntity.setFilePath(filePayload.filePath());
            fileEntity.setLanguage(filePayload.language());
            fileEntity.setLineCount(filePayload.lineCount());
            fileEntity.setCodeLines(filePayload.codeLines());
            fileEntity.setCommentLines(filePayload.commentLines());
            fileEntity.setFunctionCount(filePayload.functionCount());
            fileEntity.setClassCount(filePayload.classCount());
            fileEntity.setImportCount(filePayload.importCount());
            fileEntity.setExportCount(filePayload.exportCount());
            fileEntity.setHasSyntaxErrors(filePayload.hasSyntaxErrors());
            fileEntity.setParseErrorMessage(filePayload.parseErrorMessage());

            SourceFileEntity savedFile = sourceFileRepository.save(fileEntity);
            UUID fileId = savedFile.getId();
            fileIdsByPath.put(savedFile.getFilePath(), fileId);

            if (filePayload.elements() != null && !filePayload.elements().isEmpty()) {
                Map<String, UUID> elementIdsByKey = new HashMap<>();
                for (AnalysisEngineResponse.CodeElementPayload el : filePayload.elements()) {
                    CodeElementEntity elementEntity = new CodeElementEntity();
                    elementEntity.setRepositoryId(repositoryId);
                    elementEntity.setAnalysisRunId(runId);
                    elementEntity.setSourceFileId(fileId);
                    elementEntity.setElementKey(el.elementKey());
                    if (el.parentKey() != null) {
                        elementEntity.setParentElementId(elementIdsByKey.get(el.parentKey()));
                    }
                    elementEntity.setElementType(el.elementType());
                    elementEntity.setName(truncate(el.name(), 256));
                    elementEntity.setQualifiedName(truncate(el.qualifiedName(), 512));
                    elementEntity.setStartLine(el.startLine());
                    elementEntity.setEndLine(el.endLine());
                    elementEntity.setExported(el.isExported());

                    CodeElementEntity savedElement = codeElementRepository.save(elementEntity);
                    elementIdsByKey.put(el.elementKey(), savedElement.getId());
                }
            }

            if (filePayload.imports() != null) {
                for (AnalysisEngineResponse.FileImportPayload imp : filePayload.imports()) {
                    FileImportEntity importEntity = new FileImportEntity();
                    importEntity.setRepositoryId(repositoryId);
                    importEntity.setAnalysisRunId(runId);
                    importEntity.setSourceFileId(fileId);
                    importEntity.setSourceModule(truncate(imp.sourceModule(), 512));
                    importEntity.setImportedSymbols(imp.importedSymbols());
                    importEntity.setImportKind(imp.importKind());
                    importEntity.setRawStatement(imp.rawStatement());
                    importEntity.setLineNumber(imp.lineNumber());
                    importBatch.add(importEntity);
                }
            }

            if (filePayload.exports() != null) {
                for (AnalysisEngineResponse.FileExportPayload exp : filePayload.exports()) {
                    FileExportEntity exportEntity = new FileExportEntity();
                    exportEntity.setRepositoryId(repositoryId);
                    exportEntity.setAnalysisRunId(runId);
                    exportEntity.setSourceFileId(fileId);
                    exportEntity.setExportName(truncate(exp.exportName(), 256));
                    exportEntity.setExportKind(exp.exportKind());
                    exportEntity.setSourceModule(truncate(exp.sourceModule(), 512));
                    exportEntity.setLineNumber(exp.lineNumber());
                    exportBatch.add(exportEntity);
                }
            }
        }

        if (!importBatch.isEmpty()) {
            fileImportRepository.saveAll(importBatch);
        }
        if (!exportBatch.isEmpty()) {
            fileExportRepository.saveAll(exportBatch);
        }
        return fileIdsByPath;
    }

    private Map<String, UUID> upsertContributors(
            UUID repositoryId,
            UUID runId,
            List<AnalysisEngineResponse.ContributorPayload> payloads
    ) {
        Map<String, ContributorEntity> existingByEmail = new HashMap<>();
        for (ContributorEntity existing : contributorRepository.findByRepositoryIdOrderByCommitCountDesc(repositoryId)) {
            existingByEmail.put(existing.getEmail().toLowerCase(Locale.ROOT), existing);
        }

        Map<String, UUID> resultIds = new HashMap<>();
        if (payloads == null) {
            existingByEmail.forEach((email, entity) -> resultIds.put(email, entity.getId()));
            return resultIds;
        }

        List<ContributorEntity> toSave = new ArrayList<>();
        for (AnalysisEngineResponse.ContributorPayload payload : payloads) {
            String emailKey = payload.email().trim().toLowerCase(Locale.ROOT);
            ContributorEntity entity = existingByEmail.getOrDefault(emailKey, new ContributorEntity());
            entity.setRepositoryId(repositoryId);
            entity.setAnalysisRunId(runId);
            entity.setName(truncate(payload.name(), 256));
            entity.setEmail(truncate(emailKey, 256));
            entity.setCommitCount(payload.commitCount());
            entity.setTotalInsertions(payload.totalInsertions());
            entity.setTotalDeletions(payload.totalDeletions());
            entity.setFirstCommitAt(payload.firstCommitAt());
            entity.setLastCommitAt(payload.lastCommitAt());
            toSave.add(entity);
        }

        for (ContributorEntity saved : contributorRepository.saveAll(toSave)) {
            resultIds.put(saved.getEmail().toLowerCase(Locale.ROOT), saved.getId());
        }
        return resultIds;
    }

    private void upsertCommitsAndFiles(
            UUID repositoryId,
            UUID runId,
            List<AnalysisEngineResponse.CommitPayload> payloads,
            Map<String, UUID> contributorIdByEmail
    ) {
        if (payloads == null || payloads.isEmpty()) {
            return;
        }

        Map<String, CommitEntity> existingBySha = new HashMap<>();
        for (CommitEntity existing : commitRepository.findByRepositoryIdOrderByCommittedAtDesc(repositoryId)) {
            existingBySha.put(existing.getCommitSha(), existing);
        }

        List<CommitFileEntity> commitFileBatch = new ArrayList<>();
        for (AnalysisEngineResponse.CommitPayload payload : payloads) {
            CommitEntity existing = existingBySha.get(payload.commitSha());
            if (existing != null) {
                existing.setAnalysisRunId(runId);
                commitRepository.save(existing);
                continue;
            }

            CommitEntity commitEntity = new CommitEntity();
            commitEntity.setRepositoryId(repositoryId);
            commitEntity.setAnalysisRunId(runId);
            String emailKey = payload.authorEmail().trim().toLowerCase(Locale.ROOT);
            commitEntity.setContributorId(contributorIdByEmail.get(emailKey));
            commitEntity.setCommitSha(payload.commitSha());
            commitEntity.setMessage(payload.message());
            commitEntity.setAuthorName(truncate(payload.authorName(), 256));
            commitEntity.setAuthorEmail(truncate(emailKey, 256));
            commitEntity.setCommittedAt(payload.committedAt());
            commitEntity.setFilesChangedCount(payload.filesChangedCount());
            commitEntity.setTotalInsertions(payload.totalInsertions());
            commitEntity.setTotalDeletions(payload.totalDeletions());

            CommitEntity savedCommit = commitRepository.save(commitEntity);
            existingBySha.put(savedCommit.getCommitSha(), savedCommit);

            if (payload.files() != null) {
                for (AnalysisEngineResponse.CommitFilePayload cf : payload.files()) {
                    CommitFileEntity cfEntity = new CommitFileEntity();
                    cfEntity.setRepositoryId(repositoryId);
                    cfEntity.setCommitId(savedCommit.getId());
                    cfEntity.setFilePath(truncate(cf.filePath(), 1024));
                    cfEntity.setInsertions(cf.insertions());
                    cfEntity.setDeletions(cf.deletions());
                    commitFileBatch.add(cfEntity);
                }
            }
        }

        if (!commitFileBatch.isEmpty()) {
            commitFileRepository.saveAll(commitFileBatch);
        }
    }

    private void persistCoChanges(
            UUID repositoryId,
            UUID runId,
            List<AnalysisEngineResponse.CoChangePayload> payloads
    ) {
        if (payloads == null || payloads.isEmpty()) {
            return;
        }
        List<CoChangeRelationshipEntity> entities = new ArrayList<>(payloads.size());
        for (AnalysisEngineResponse.CoChangePayload payload : payloads) {
            CoChangeRelationshipEntity entity = new CoChangeRelationshipEntity();
            entity.setRepositoryId(repositoryId);
            entity.setAnalysisRunId(runId);
            entity.setFileA(truncate(payload.fileA(), 1024));
            entity.setFileB(truncate(payload.fileB(), 1024));
            entity.setCoChangeCount(payload.coChangeCount());
            entity.setFirstSeenAt(payload.firstSeenAt());
            entity.setLastSeenAt(payload.lastSeenAt());
            entities.add(entity);
        }
        coChangeRelationshipRepository.saveAll(entities);
    }

    private String serializeMap(Map<String, Integer> map) {
        if (map == null) {
            return "{}";
        }
        try {
            return objectMapper.writeValueAsString(map);
        } catch (JsonProcessingException ex) {
            log.warn("Failed to serialize language distribution map: {}", ex.getMessage());
            return "{}";
        }
    }

    private String truncate(String value, int maxLen) {
        if (value == null || value.length() <= maxLen) {
            return value;
        }
        return value.substring(0, maxLen);
    }
}
