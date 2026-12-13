package com.codemri.api.dto;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public record ArchitectureOverviewResponse(
        UUID repositoryId,
        UUID analysisRunId,
        String architectureStatus,
        String dependencyStatus,
        int totalComponents,
        int totalModules,
        int totalFiles,
        int internalDependencyCount,
        int externalDependencyCount,
        int unresolvedDependencyCount,
        int totalFunctionCalls,
        int circularDependencyCount,
        Map<String, Integer> classificationCounts,
        List<List<String>> circularComponentGroups,
        List<ArchitectureComponentSummaryDto> components
) {
}
