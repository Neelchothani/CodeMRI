package com.codemri.api.dto;

import com.codemri.api.entity.IngestionStatus;
import com.codemri.api.entity.RepositoryStatus;

import java.time.Instant;
import java.util.UUID;

public record AnalysisStatusResponse(
        UUID repositoryId,
        UUID analysisRunId,
        RepositoryStatus repositoryStatus,
        IngestionStatus ingestionStatus,
        String runStatus,
        String parserStatus,
        String miningStatus,
        String dependencyStatus,
        String architectureStatus,
        Integer historyDepthRequested,
        boolean shallowHistory,
        String historyNote,
        Instant startedAt,
        Instant completedAt,
        String errorMessage
) {
}
