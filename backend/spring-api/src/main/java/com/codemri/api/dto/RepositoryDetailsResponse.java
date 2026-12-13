package com.codemri.api.dto;

import com.codemri.api.entity.RepositoryStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record RepositoryDetailsResponse(
        UUID id,
        String repositoryUrl,
        String owner,
        String name,
        RepositoryStatus status,
        String analysisEngineStatus,
        String analysisMessage,
        String pipelineStage,
        List<String> implementedModules,
        List<String> pendingModules,
        Instant createdAt,
        Instant updatedAt
) {
}
