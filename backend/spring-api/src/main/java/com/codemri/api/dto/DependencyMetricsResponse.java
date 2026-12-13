package com.codemri.api.dto;

import java.util.List;
import java.util.UUID;

public record DependencyMetricsResponse(
        UUID repositoryId,
        UUID analysisRunId,
        int circularFileCount,
        int sccCount,
        List<List<String>> circularDependencyGroups,
        List<DependencyMetricItemDto> fileMetrics,
        List<ArchitectureComponentSummaryDto> componentMetrics
) {
}
