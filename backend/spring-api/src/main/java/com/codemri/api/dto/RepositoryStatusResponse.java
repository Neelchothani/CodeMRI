package com.codemri.api.dto;

import com.codemri.api.entity.IngestionStatus;
import com.codemri.api.entity.RepositoryStatus;

import java.time.Instant;
import java.util.UUID;

public record RepositoryStatusResponse(
        UUID id,
        String repositoryUrl,
        String owner,
        String name,
        RepositoryStatus status,
        String analysisEngineStatus,
        String analysisMessage,
        String description,
        String defaultBranch,
        String primaryLanguage,
        Integer starsCount,
        Integer forksCount,
        Integer openIssuesCount,
        Long repoSizeKb,
        Instant repoCreatedAt,
        Instant repoUpdatedAt,
        IngestionStatus ingestionStatus,
        String workspaceReference,
        String clonedCommitSha,
        Integer ingestedFileCount,
        Instant ingestionStartedAt,
        Instant ingestionCompletedAt,
        String errorMessage,
        Instant createdAt,
        Instant updatedAt
) {
}
