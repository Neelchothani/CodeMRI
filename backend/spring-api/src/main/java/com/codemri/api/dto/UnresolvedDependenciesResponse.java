package com.codemri.api.dto;

import java.util.List;
import java.util.UUID;

public record UnresolvedDependenciesResponse(
        UUID repositoryId,
        UUID analysisRunId,
        int unresolvedImportCount,
        int unresolvedCallCount,
        List<UnresolvedDependencyItemDto> unresolvedDependencies,
        List<UnresolvedCallItemDto> unresolvedCalls
) {
}
