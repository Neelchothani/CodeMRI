package com.codemri.api.service;

import com.codemri.api.dto.AnalysisEngineHealthPayload;
import com.codemri.api.dto.AnalysisEngineRequest;
import com.codemri.api.dto.AnalysisEngineResponse;
import com.codemri.api.dto.RepositoryDetailsResponse;
import com.codemri.api.dto.RepositoryStatusResponse;
import com.codemri.api.dto.RepositorySubmissionRequest;
import com.codemri.api.entity.RepositoryEntity;
import com.codemri.api.entity.RepositoryStatus;
import com.codemri.api.exception.InvalidRepositoryUrlException;
import com.codemri.api.exception.ResourceNotFoundException;
import com.codemri.api.repository.RepositoryEntityRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
            "^https://github\\.com/([A-Za-z0-9_.-]+)/([A-Za-z0-9_.-]+?)(?:\\.git)?/?$"
    );

    private final RepositoryEntityRepository repositoryRepository;
    private final AnalysisEngineClient analysisEngineClient;

    public RepositoryService(
            RepositoryEntityRepository repositoryRepository,
            AnalysisEngineClient analysisEngineClient
    ) {
        this.repositoryRepository = repositoryRepository;
        this.analysisEngineClient = analysisEngineClient;
    }

    @Transactional
    public RepositoryStatusResponse submitRepository(RepositorySubmissionRequest request) {
        ParsedGitHubRepo parsed = parseGitHubUrl(request.repositoryUrl());

        RepositoryEntity entity = repositoryRepository
                .findByRepositoryUrlIgnoreCase(parsed.canonicalUrl())
                .orElseGet(() -> {
                    RepositoryEntity created = new RepositoryEntity();
                    created.setRepositoryUrl(parsed.canonicalUrl());
                    created.setOwner(parsed.owner());
                    created.setName(parsed.name());
                    created.setStatus(RepositoryStatus.REGISTERED);
                    return created;
                });

        entity.setStatus(RepositoryStatus.ANALYSING);
        RepositoryEntity saved = repositoryRepository.save(entity);

        AnalysisEngineRequest engineRequest = new AnalysisEngineRequest(
                saved.getId().toString(),
                saved.getRepositoryUrl(),
                saved.getOwner(),
                saved.getName()
        );

        Optional<AnalysisEngineResponse> engineResponse = analysisEngineClient.triggerAnalysis(engineRequest);
        if (engineResponse.isPresent()) {
            AnalysisEngineResponse response = engineResponse.get();
            saved.setAnalysisEngineStatus(response.status());
            saved.setAnalysisMessage(response.message());
            if ("NOT_IMPLEMENTED".equalsIgnoreCase(response.status())) {
                saved.setStatus(RepositoryStatus.PIPELINE_NOT_IMPLEMENTED);
            } else {
                saved.setStatus(RepositoryStatus.COMPLETED);
            }
        } else {
            saved.setStatus(RepositoryStatus.ANALYSIS_ENGINE_UNAVAILABLE);
            saved.setAnalysisEngineStatus("UNREACHABLE");
            saved.setAnalysisMessage(
                    "Repository was persisted, but the Python analysis engine is currently unreachable."
            );
        }

        RepositoryEntity updated = repositoryRepository.save(saved);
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
            pipelineStage = payload.pipelineStage() != null ? payload.pipelineStage() : "foundation";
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
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    private record ParsedGitHubRepo(String canonicalUrl, String owner, String name) {
    }
}
