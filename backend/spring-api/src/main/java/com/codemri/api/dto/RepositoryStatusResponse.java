package com.codemri.api.dto;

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
        Instant createdAt,
        Instant updatedAt
) {
}
