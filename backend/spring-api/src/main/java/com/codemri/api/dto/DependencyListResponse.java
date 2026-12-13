package com.codemri.api.dto;

import java.util.List;
import java.util.UUID;

public record DependencyListResponse(
        UUID repositoryId,
        UUID analysisRunId,
        int totalCount,
        int internalCount,
        int externalCount,
        int unresolvedCount,
        List<DependencyEdgeDto> edges
) {
}
