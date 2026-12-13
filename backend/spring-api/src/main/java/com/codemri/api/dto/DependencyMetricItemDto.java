package com.codemri.api.dto;

import java.util.UUID;

public record DependencyMetricItemDto(
        UUID id,
        UUID sourceFileId,
        String filePath,
        String language,
        int inDegree,
        int outDegree,
        int fanIn,
        int fanOut,
        int internalDependencyCount,
        int externalDependencyCount,
        int unresolvedDependencyCount,
        int dependencyDepth,
        double dependencyConcentration,
        double structuralCentrality,
        int sccId,
        boolean circular
) {
}
