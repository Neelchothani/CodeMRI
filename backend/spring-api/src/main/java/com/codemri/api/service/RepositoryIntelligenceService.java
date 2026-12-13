package com.codemri.api.service;

import com.codemri.api.dto.AnalysisStatusResponse;
import com.codemri.api.dto.CoChangeResponse;
import com.codemri.api.dto.CommitHistoryResponse;
import com.codemri.api.dto.ContributorResponse;
import com.codemri.api.dto.RepositorySummaryResponse;
import com.codemri.api.dto.SourceFileStructureResponse;
import com.codemri.api.dto.SourceFileSummaryResponse;
import com.codemri.api.entity.AnalysisRunEntity;
import com.codemri.api.entity.CommitEntity;
import com.codemri.api.entity.CommitFileEntity;
import com.codemri.api.entity.RepositoryEntity;
import com.codemri.api.entity.SourceFileEntity;
import com.codemri.api.exception.ResourceNotFoundException;
import com.codemri.api.repository.AnalysisRunRepository;
import com.codemri.api.repository.CoChangeRelationshipRepository;
import com.codemri.api.repository.CodeElementRepository;
import com.codemri.api.repository.CommitFileRepository;
import com.codemri.api.repository.CommitRepository;
import com.codemri.api.repository.ContributorRepository;
import com.codemri.api.repository.FileExportRepository;
import com.codemri.api.repository.FileImportRepository;
import com.codemri.api.repository.RepositoryEntityRepository;
import com.codemri.api.repository.SourceFileRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class RepositoryIntelligenceService {

    private static final DateTimeFormatter DAY_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE.withZone(ZoneOffset.UTC);

    private final RepositoryEntityRepository repositoryRepository;
    private final AnalysisRunRepository analysisRunRepository;
    private final SourceFileRepository sourceFileRepository;
    private final CodeElementRepository codeElementRepository;
    private final FileImportRepository fileImportRepository;
    private final FileExportRepository fileExportRepository;
    private final ContributorRepository contributorRepository;
    private final CommitRepository commitRepository;
    private final CommitFileRepository commitFileRepository;
    private final CoChangeRelationshipRepository coChangeRelationshipRepository;
    private final ObjectMapper objectMapper;

    public RepositoryIntelligenceService(
            RepositoryEntityRepository repositoryRepository,
            AnalysisRunRepository analysisRunRepository,
            SourceFileRepository sourceFileRepository,
            CodeElementRepository codeElementRepository,
            FileImportRepository fileImportRepository,
            FileExportRepository fileExportRepository,
            ContributorRepository contributorRepository,
            CommitRepository commitRepository,
            CommitFileRepository commitFileRepository,
            CoChangeRelationshipRepository coChangeRelationshipRepository,
            ObjectMapper objectMapper
    ) {
        this.repositoryRepository = repositoryRepository;
        this.analysisRunRepository = analysisRunRepository;
        this.sourceFileRepository = sourceFileRepository;
        this.codeElementRepository = codeElementRepository;
        this.fileImportRepository = fileImportRepository;
        this.fileExportRepository = fileExportRepository;
        this.contributorRepository = contributorRepository;
        this.commitRepository = commitRepository;
        this.commitFileRepository = commitFileRepository;
        this.coChangeRelationshipRepository = coChangeRelationshipRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public AnalysisStatusResponse getAnalysisStatus(UUID repositoryId) {
        RepositoryEntity repo = requireRepo(repositoryId);
        Optional<AnalysisRunEntity> latestRun = analysisRunRepository
                .findTopByRepositoryIdOrderByStartedAtDesc(repositoryId);

        if (latestRun.isEmpty()) {
            return new AnalysisStatusResponse(
                    repo.getId(),
                    null,
                    repo.getStatus(),
                    repo.getIngestionStatus(),
                    "PENDING",
                    "NOT_IMPLEMENTED",
                    "NOT_IMPLEMENTED",
                    "NOT_IMPLEMENTED",
                    "NOT_IMPLEMENTED",
                    null,
                    false,
                    null,
                    repo.getIngestionStartedAt(),
                    repo.getIngestionCompletedAt(),
                    repo.getErrorMessage()
            );
        }

        AnalysisRunEntity run = latestRun.get();
        return new AnalysisStatusResponse(
                repo.getId(),
                run.getId(),
                repo.getStatus(),
                repo.getIngestionStatus(),
                run.getStatus(),
                run.getParserStatus(),
                run.getMiningStatus(),
                run.getDependencyStatus(),
                run.getArchitectureStatus(),
                run.getHistoryDepthRequested(),
                run.isShallowHistory(),
                run.getHistoryNote(),
                run.getStartedAt(),
                run.getCompletedAt(),
                run.getErrorMessage() != null ? run.getErrorMessage() : repo.getErrorMessage()
        );
    }

    @Transactional(readOnly = true)
    public RepositorySummaryResponse getCodeSummary(UUID repositoryId) {
        RepositoryEntity repo = requireRepo(repositoryId);
        AnalysisRunEntity run = analysisRunRepository
                .findTopByRepositoryIdOrderByStartedAtDesc(repositoryId)
                .orElse(null);

        if (run == null) {
            return new RepositorySummaryResponse(
                    repo.getId(),
                    null,
                    repo.getOwner(),
                    repo.getName(),
                    repo.getStatus().name(),
                    "PENDING",
                    "PENDING",
                    0, 0, 0, 0, 0,
                    0, 0, 0, 0, 0, 0,
                    0, 0, 0,
                    true,
                    null,
                    Map.of(),
                    Map.of(),
                    repo.getCreatedAt(),
                    repo.getUpdatedAt()
            );
        }

        return new RepositorySummaryResponse(
                repo.getId(),
                run.getId(),
                repo.getOwner(),
                repo.getName(),
                run.getStatus(),
                run.getParserStatus(),
                run.getMiningStatus(),
                run.getTotalFilesScanned(),
                run.getSupportedFilesParsed(),
                run.getUnsupportedFilesCount(),
                run.getSkippedFilesCount(),
                run.getSyntaxErrorFilesCount(),
                run.getTotalLinesOfCode(),
                run.getTotalCommentLines(),
                run.getTotalClasses(),
                run.getTotalFunctions(),
                run.getTotalImports(),
                run.getTotalExports(),
                run.getTotalCommitsAnalysed(),
                run.getUniqueContributorsCount(),
                run.getTotalCoChangePairs(),
                run.isShallowHistory(),
                run.getHistoryNote(),
                deserializeMap(run.getLanguageDistributionJson()),
                deserializeMap(run.getUnsupportedLanguagesJson()),
                run.getStartedAt(),
                run.getCompletedAt()
        );
    }

    @Transactional(readOnly = true)
    public List<SourceFileSummaryResponse> getFileStructure(
            UUID repositoryId,
            String language,
            String search
    ) {
        requireRepo(repositoryId);
        Optional<AnalysisRunEntity> latestRun = analysisRunRepository
                .findTopByRepositoryIdOrderByStartedAtDesc(repositoryId);

        if (latestRun.isEmpty()) {
            return List.of();
        }

        String langFilter = language != null && !language.isBlank() ? language.trim().toLowerCase(Locale.ROOT) : null;
        String searchFilter = search != null && !search.isBlank() ? search.trim().toLowerCase(Locale.ROOT) : null;

        return sourceFileRepository.findByAnalysisRunIdOrderByFilePathAsc(latestRun.get().getId())
                .stream()
                .filter(f -> langFilter == null || f.getLanguage().toLowerCase(Locale.ROOT).equals(langFilter))
                .filter(f -> searchFilter == null || f.getFilePath().toLowerCase(Locale.ROOT).contains(searchFilter))
                .map(f -> new SourceFileSummaryResponse(
                        f.getId(),
                        f.getFilePath(),
                        f.getLanguage(),
                        f.getLineCount(),
                        f.getCodeLines(),
                        f.getCommentLines(),
                        f.getFunctionCount(),
                        f.getClassCount(),
                        f.getImportCount(),
                        f.getExportCount(),
                        f.isHasSyntaxErrors(),
                        f.getParseErrorMessage()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public SourceFileStructureResponse getFileDetails(UUID repositoryId, UUID fileId) {
        requireRepo(repositoryId);
        SourceFileEntity file = sourceFileRepository.findByIdAndRepositoryId(fileId, repositoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Source file not found: " + fileId));

        List<SourceFileStructureResponse.CodeElementItem> elements = codeElementRepository
                .findBySourceFileIdOrderByStartLineAsc(file.getId())
                .stream()
                .map(el -> new SourceFileStructureResponse.CodeElementItem(
                        el.getId(),
                        el.getParentElementId(),
                        el.getElementType(),
                        el.getName(),
                        el.getQualifiedName(),
                        el.getStartLine(),
                        el.getEndLine(),
                        el.isExported()
                ))
                .toList();

        List<SourceFileStructureResponse.FileImportItem> imports = fileImportRepository
                .findBySourceFileIdOrderByLineNumberAsc(file.getId())
                .stream()
                .map(imp -> new SourceFileStructureResponse.FileImportItem(
                        imp.getId(),
                        imp.getSourceModule(),
                        imp.getImportedSymbols(),
                        imp.getImportKind(),
                        imp.getRawStatement(),
                        imp.getLineNumber()
                ))
                .toList();

        List<SourceFileStructureResponse.FileExportItem> exports = fileExportRepository
                .findBySourceFileIdOrderByLineNumberAsc(file.getId())
                .stream()
                .map(exp -> new SourceFileStructureResponse.FileExportItem(
                        exp.getId(),
                        exp.getExportName(),
                        exp.getExportKind(),
                        exp.getSourceModule(),
                        exp.getLineNumber()
                ))
                .toList();

        return new SourceFileStructureResponse(
                file.getId(),
                file.getAnalysisRunId(),
                file.getFilePath(),
                file.getLanguage(),
                file.getLineCount(),
                file.getCodeLines(),
                file.getCommentLines(),
                file.isHasSyntaxErrors(),
                file.getParseErrorMessage(),
                elements,
                imports,
                exports
        );
    }

    @Transactional(readOnly = true)
    public CommitHistoryResponse getCommitHistory(UUID repositoryId, int limit) {
        requireRepo(repositoryId);
        int boundedLimit = Math.max(1, Math.min(limit, 500));

        AnalysisRunEntity run = analysisRunRepository
                .findTopByRepositoryIdOrderByStartedAtDesc(repositoryId)
                .orElse(null);

        List<CommitEntity> allCommits = commitRepository.findByRepositoryIdOrderByCommittedAtDesc(repositoryId);
        List<CommitEntity> recentCommits = allCommits.size() > boundedLimit
                ? allCommits.subList(0, boundedLimit)
                : allCommits;

        Map<UUID, List<CommitFileEntity>> filesByCommit = recentCommits.isEmpty()
                ? Map.of()
                : commitFileRepository.findByCommitIdIn(
                        recentCommits.stream().map(CommitEntity::getId).toList()
                ).stream().collect(Collectors.groupingBy(CommitFileEntity::getCommitId));

        List<CommitHistoryResponse.CommitItem> commitItems = recentCommits.stream()
                .map(c -> new CommitHistoryResponse.CommitItem(
                        c.getId(),
                        c.getCommitSha(),
                        c.getMessage(),
                        c.getAuthorName(),
                        c.getAuthorEmail(),
                        c.getCommittedAt(),
                        c.getFilesChangedCount(),
                        c.getTotalInsertions(),
                        c.getTotalDeletions(),
                        filesByCommit.getOrDefault(c.getId(), List.of()).stream()
                                .map(cf -> new CommitHistoryResponse.CommitFileItem(
                                        cf.getFilePath(),
                                        cf.getInsertions(),
                                        cf.getDeletions()
                                ))
                                .toList()
                ))
                .toList();

        List<CommitHistoryResponse.FileChangeFrequencyItem> topFiles = commitFileRepository
                .findTopModifiedFiles(repositoryId, PageRequest.of(0, 25))
                .stream()
                .map(row -> new CommitHistoryResponse.FileChangeFrequencyItem(
                        (String) row[0],
                        ((Number) row[1]).intValue(),
                        ((Number) row[2]).intValue(),
                        ((Number) row[3]).intValue()
                ))
                .toList();

        Map<String, Integer> activityByDay = new TreeMap<>();
        for (CommitEntity c : allCommits) {
            String day = DAY_FORMATTER.format(c.getCommittedAt());
            activityByDay.merge(day, 1, Integer::sum);
        }
        List<CommitHistoryResponse.CommitActivityItem> timeline = new ArrayList<>(activityByDay.size());
        activityByDay.forEach((day, count) ->
                timeline.add(new CommitHistoryResponse.CommitActivityItem(day, count))
        );

        return new CommitHistoryResponse(
                repositoryId,
                run != null ? run.getId() : null,
                allCommits.size(),
                run != null && run.isShallowHistory(),
                run != null ? run.getHistoryNote() : null,
                commitItems,
                topFiles,
                timeline
        );
    }

    @Transactional(readOnly = true)
    public List<ContributorResponse> getContributors(UUID repositoryId) {
        requireRepo(repositoryId);
        return contributorRepository.findByRepositoryIdOrderByCommitCountDesc(repositoryId)
                .stream()
                .map(c -> new ContributorResponse(
                        c.getId(),
                        c.getName(),
                        c.getEmail(),
                        c.getCommitCount(),
                        c.getTotalInsertions(),
                        c.getTotalDeletions(),
                        c.getFirstCommitAt(),
                        c.getLastCommitAt()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CoChangeResponse> getCoChanges(UUID repositoryId, int limit) {
        requireRepo(repositoryId);
        int boundedLimit = Math.max(1, Math.min(limit, 500));

        Optional<AnalysisRunEntity> latestRun = analysisRunRepository
                .findTopByRepositoryIdOrderByStartedAtDesc(repositoryId);
        if (latestRun.isEmpty()) {
            return List.of();
        }

        return coChangeRelationshipRepository
                .findByAnalysisRunIdOrderByCoChangeCountDesc(
                        latestRun.get().getId(),
                        PageRequest.of(0, boundedLimit)
                )
                .stream()
                .map(cc -> new CoChangeResponse(
                        cc.getId(),
                        cc.getFileA(),
                        cc.getFileB(),
                        cc.getCoChangeCount(),
                        cc.getFirstSeenAt(),
                        cc.getLastSeenAt()
                ))
                .toList();
    }

    private RepositoryEntity requireRepo(UUID repositoryId) {
        return repositoryRepository.findById(repositoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Repository not found with id: " + repositoryId));
    }

    private Map<String, Integer> deserializeMap(String json) {
        if (json == null || json.isBlank()) {
            return Collections.emptyMap();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception ex) {
            return Collections.emptyMap();
        }
    }
}
