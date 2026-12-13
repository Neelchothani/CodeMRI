package com.codemri.api.service;

import com.codemri.api.dto.AnalysisEngineCallResult;
import com.codemri.api.dto.AnalysisEngineHealthPayload;
import com.codemri.api.dto.AnalysisEngineRequest;
import com.codemri.api.dto.AnalysisEngineResponse;
import com.codemri.api.dto.GitHubRepositoryMetadata;
import com.codemri.api.dto.ReanalyzeRequest;
import com.codemri.api.dto.RepositoryDetailsResponse;
import com.codemri.api.dto.RepositoryStatusResponse;
import com.codemri.api.dto.RepositorySubmissionRequest;
import com.codemri.api.entity.IngestionStatus;
import com.codemri.api.entity.RepositoryEntity;
import com.codemri.api.entity.RepositoryStatus;
import com.codemri.api.exception.ExternalServiceException;
import com.codemri.api.exception.InvalidRepositoryUrlException;
import com.codemri.api.exception.ResourceNotFoundException;
import com.codemri.api.repository.RepositoryEntityRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class RepositoryService {

    private static final Pattern GITHUB_REPO_PATTERN = Pattern.compile(
            "^https://github\\.com/([A-Za-z0-9](?:[A-Za-z0-9-]{0,37}[A-Za-z0-9])?)/([A-Za-z0-9._-]+?)(?:\\.git)?/?$"
    );

    private final RepositoryEntityRepository repositoryRepository;
    private final AnalysisEngineClient analysisEngineClient;
    private final GitHubApiClient gitHubApiClient;
    private final AnalysisPersistenceService analysisPersistenceService;
    private final TransactionTemplate transactionTemplate;

    public RepositoryService(
            RepositoryEntityRepository repositoryRepository,
            AnalysisEngineClient analysisEngineClient,
            GitHubApiClient gitHubApiClient,
            AnalysisPersistenceService analysisPersistenceService,
            TransactionTemplate transactionTemplate
    ) {
        this.repositoryRepository = repositoryRepository;
        this.analysisEngineClient = analysisEngineClient;
        this.gitHubApiClient = gitHubApiClient;
        this.analysisPersistenceService = analysisPersistenceService;
        this.transactionTemplate = transactionTemplate;
    }

    public RepositoryStatusResponse submitRepository(RepositorySubmissionRequest request) {
        ParsedGitHubRepo parsed = parseGitHubUrl(request.repositoryUrl());
        GitHubRepositoryMetadata metadata = gitHubApiClient.fetchRepositoryMetadata(
                parsed.owner(), parsed.name()
        );

        Instant startedAt = Instant.now();
        RepositoryEntity prepared = transactionTemplate.execute(status -> {
            RepositoryEntity entity = repositoryRepository
                    .findByRepositoryUrlIgnoreCase(metadata.canonicalUrl())
                    .or(() -> repositoryRepository.findByRepositoryUrlIgnoreCase(parsed.canonicalUrl()))
                    .orElseGet(RepositoryEntity::new);

            entity.setRepositoryUrl(metadata.canonicalUrl());
            entity.setOwner(metadata.owner());
            entity.setName(metadata.name());
            entity.setDescription(metadata.description());
            entity.setDefaultBranch(metadata.defaultBranch());
            entity.setPrimaryLanguage(metadata.primaryLanguage());
            entity.setStarsCount(metadata.starsCount());
            entity.setForksCount(metadata.forksCount());
            entity.setOpenIssuesCount(metadata.openIssuesCount());
            entity.setRepoSizeKb(metadata.sizeKb());
            entity.setRepoCreatedAt(metadata.repoCreatedAt());
            entity.setRepoUpdatedAt(metadata.repoUpdatedAt());
            entity.setStatus(RepositoryStatus.ANALYSING);
            entity.setIngestionStatus(IngestionStatus.IN_PROGRESS);
            entity.setIngestionStartedAt(startedAt);
            entity.setIngestionCompletedAt(null);
            entity.setErrorMessage(null);
            return repositoryRepository.save(entity);
        });

        if (prepared == null) {
            throw new IllegalStateException("Failed to persist repository record before analysis.");
        }

        return runAnalysisPipeline(
                prepared,
                startedAt,
                request.historyDepth(),
                Boolean.TRUE.equals(request.fullHistory())
        );
    }

    public RepositoryStatusResponse reanalyzeRepository(UUID id, ReanalyzeRequest request) {
        RepositoryEntity existing = findOrThrow(id);
        Instant startedAt = Instant.now();
        RepositoryEntity prepared = transactionTemplate.execute(status -> {
            RepositoryEntity entity = findOrThrow(existing.getId());
            entity.setStatus(RepositoryStatus.ANALYSING);
            entity.setIngestionStatus(IngestionStatus.IN_PROGRESS);
            entity.setIngestionStartedAt(startedAt);
            entity.setIngestionCompletedAt(null);
            entity.setErrorMessage(null);
            return repositoryRepository.save(entity);
        });
        if (prepared == null) {
            throw new IllegalStateException("Failed to prepare repository for re-analysis.");
        }
        return runAnalysisPipeline(
                prepared,
                startedAt,
                request != null ? request.historyDepth() : null,
                request != null && Boolean.TRUE.equals(request.fullHistory())
        );
    }

    private RepositoryStatusResponse runAnalysisPipeline(
            RepositoryEntity prepared,
            Instant startedAt,
            Integer historyDepth,
            boolean fullHistory
    ) {
        AnalysisEngineRequest engineRequest = new AnalysisEngineRequest(
                prepared.getId().toString(),
                prepared.getRepositoryUrl(),
                prepared.getOwner(),
                prepared.getName(),
                prepared.getDefaultBranch(),
                historyDepth,
                fullHistory
        );

        AnalysisEngineCallResult callResult = analysisEngineClient.triggerIngestion(engineRequest);

        RepositoryEntity updated = transactionTemplate.execute(status -> {
            RepositoryEntity entity = findOrThrow(prepared.getId());

            if (callResult.outcome() == AnalysisEngineCallResult.Outcome.SUCCESS && callResult.response() != null) {
                AnalysisEngineResponse response = callResult.response();
                entity.setAnalysisEngineStatus(response.status());
                entity.setAnalysisMessage(response.message());
                entity.setErrorMessage(null);

                if ("NOT_IMPLEMENTED".equalsIgnoreCase(response.status())) {
                    entity.setStatus(RepositoryStatus.PIPELINE_NOT_IMPLEMENTED);
                    entity.setIngestionStatus(IngestionStatus.PENDING);
                } else {
                    entity.setIngestionStatus(IngestionStatus.CLONED);
                    entity.setWorkspaceReference(response.workspaceReference());
                    entity.setClonedCommitSha(response.clonedCommitSha());
                    entity.setIngestedFileCount(response.ingestedFileCount());
                    if (response.ingestionStartedAt() != null) {
                        entity.setIngestionStartedAt(response.ingestionStartedAt());
                    }
                    entity.setIngestionCompletedAt(
                            response.ingestionCompletedAt() != null
                                    ? response.ingestionCompletedAt()
                                    : Instant.now()
                    );

                    if ("ANALYSED".equalsIgnoreCase(response.status())) {
                        entity.setStatus(RepositoryStatus.ANALYSED);
                    } else if ("PARTIAL".equalsIgnoreCase(response.status())) {
                        entity.setStatus(RepositoryStatus.PARTIAL);
                    } else {
                        entity.setStatus(RepositoryStatus.INGESTED);
                    }
                }
            } else if (callResult.outcome() == AnalysisEngineCallResult.Outcome.UNREACHABLE) {
                entity.setStatus(RepositoryStatus.ANALYSIS_ENGINE_UNAVAILABLE);
                entity.setIngestionStatus(IngestionStatus.FAILED);
                entity.setAnalysisEngineStatus("UNREACHABLE");
                entity.setAnalysisMessage(
                        "Repository metadata was saved, but the Python analysis engine is currently unreachable."
                );
                entity.setErrorMessage(callResult.errorMessage());
                entity.setIngestionCompletedAt(Instant.now());
            } else {
                entity.setStatus(RepositoryStatus.FAILED);
                entity.setIngestionStatus(IngestionStatus.FAILED);
                entity.setAnalysisEngineStatus("FAILED");
                entity.setAnalysisMessage(callResult.errorMessage());
                entity.setErrorMessage(callResult.errorMessage());
                entity.setIngestionCompletedAt(Instant.now());
            }

            return repositoryRepository.save(entity);
        });

        if (callResult.outcome() == AnalysisEngineCallResult.Outcome.FAILED) {
            HttpStatus mappedStatus = switch (callResult.httpStatus()) {
                case 404 -> HttpStatus.NOT_FOUND;
                case 413 -> HttpStatus.UNPROCESSABLE_ENTITY;
                case 504 -> HttpStatus.GATEWAY_TIMEOUT;
                default -> HttpStatus.BAD_GATEWAY;
            };
            throw new ExternalServiceException(mappedStatus, callResult.errorMessage());
        }

        if (callResult.outcome() == AnalysisEngineCallResult.Outcome.SUCCESS
                && callResult.response() != null
                && (callResult.response().parsing() != null || callResult.response().mining() != null)) {
            analysisPersistenceService.persistAnalysisResult(
                    updated.getId(),
                    startedAt,
                    callResult.response()
            );
        }

        return toStatusResponse(updated);
    }

    @Transactional(readOnly = true)
    public List<RepositoryStatusResponse> listRepositories() {
        return repositoryRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(this::toStatusResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public RepositoryStatusResponse getRepositoryStatus(UUID id) {
        RepositoryEntity entity = findOrThrow(id);
        return toStatusResponse(entity);
    }

    @Transactional(readOnly = true)
    public RepositoryDetailsResponse getRepositoryDetails(UUID id) {
        RepositoryEntity entity = findOrThrow(id);

        String pipelineStage = "unknown";
        List<String> implementedModules = List.of();
        List<String> pendingModules = List.of();

        Optional<AnalysisEngineHealthPayload> health = analysisEngineClient.checkHealth();
        if (health.isPresent()) {
            AnalysisEngineHealthPayload payload = health.get();
            pipelineStage = payload.pipelineStage() != null ? payload.pipelineStage() : "phase-2-intelligence";
            if (payload.modules() != null) {
                List<String> ready = new ArrayList<>();
                List<String> pending = new ArrayList<>();
                for (Map.Entry<String, String> entry : payload.modules().entrySet()) {
                    if ("READY".equalsIgnoreCase(entry.getValue())) {
                        ready.add(entry.getKey());
                    } else {
                        pending.add(entry.getKey());
                    }
                }
                implementedModules = ready;
                pendingModules = pending;
            }
        } else {
            pipelineStage = "engine_unreachable";
        }

        return new RepositoryDetailsResponse(
                entity.getId(),
                entity.getRepositoryUrl(),
                entity.getOwner(),
                entity.getName(),
                entity.getStatus(),
                entity.getAnalysisEngineStatus(),
                entity.getAnalysisMessage(),
                entity.getDescription(),
                entity.getDefaultBranch(),
                entity.getPrimaryLanguage(),
                entity.getStarsCount(),
                entity.getForksCount(),
                entity.getOpenIssuesCount(),
                entity.getRepoSizeKb(),
                entity.getRepoCreatedAt(),
                entity.getRepoUpdatedAt(),
                entity.getIngestionStatus(),
                entity.getWorkspaceReference(),
                entity.getClonedCommitSha(),
                entity.getIngestedFileCount(),
                entity.getIngestionStartedAt(),
                entity.getIngestionCompletedAt(),
                entity.getErrorMessage(),
                pipelineStage,
                implementedModules,
                pendingModules,
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    private RepositoryEntity findOrThrow(UUID id) {
        return repositoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Repository not found with id: " + id));
    }

    private ParsedGitHubRepo parseGitHubUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            throw new InvalidRepositoryUrlException("Repository URL cannot be blank.");
        }
        String trimmed = rawUrl.trim();
        Matcher matcher = GITHUB_REPO_PATTERN.matcher(trimmed);
        if (!matcher.matches()) {
            throw new InvalidRepositoryUrlException(
                    "Invalid GitHub repository URL. Expected format: https://github.com/<owner>/<repository>"
            );
        }
        String owner = matcher.group(1);
        String name = matcher.group(2);
        if (".".equals(name) || "..".equals(name) || name.contains("..")) {
            throw new InvalidRepositoryUrlException("Repository URL contains invalid path segments.");
        }
        String canonicalUrl = "https://github.com/" + owner + "/" + name;
        return new ParsedGitHubRepo(canonicalUrl, owner, name);
    }

    private RepositoryStatusResponse toStatusResponse(RepositoryEntity entity) {
        return new RepositoryStatusResponse(
                entity.getId(),
                entity.getRepositoryUrl(),
                entity.getOwner(),
                entity.getName(),
                entity.getStatus(),
                entity.getAnalysisEngineStatus(),
                entity.getAnalysisMessage(),
                entity.getDescription(),
                entity.getDefaultBranch(),
                entity.getPrimaryLanguage(),
                entity.getStarsCount(),
                entity.getForksCount(),
                entity.getOpenIssuesCount(),
                entity.getRepoSizeKb(),
                entity.getRepoCreatedAt(),
                entity.getRepoUpdatedAt(),
                entity.getIngestionStatus(),
                entity.getWorkspaceReference(),
                entity.getClonedCommitSha(),
                entity.getIngestedFileCount(),
                entity.getIngestionStartedAt(),
                entity.getIngestionCompletedAt(),
                entity.getErrorMessage(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    private record ParsedGitHubRepo(String canonicalUrl, String owner, String name) {
    }
}
