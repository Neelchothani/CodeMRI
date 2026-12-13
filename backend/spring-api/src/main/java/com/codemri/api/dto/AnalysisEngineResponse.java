package com.codemri.api.dto;

import java.time.Instant;
import java.util.List;

public record AnalysisEngineResponse(
        String repositoryId,
        String repositoryUrl,
        String owner,
        String name,
        String status,
        String pipelineStage,
        String ingestionStatus,
        String workspaceReference,
        String clonedCommitSha,
        Integer ingestedFileCount,
        Instant ingestionStartedAt,
        Instant ingestionCompletedAt,
        String message,
        List<String> implementedModules,
        List<String> pendingModules
) {
}
