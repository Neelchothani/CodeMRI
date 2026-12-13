package com.codemri.api.dto;

import java.util.List;
import java.util.UUID;

public record FileDependencyDetailsResponse(
        UUID repositoryId,
        UUID analysisRunId,
        UUID fileId,
        String filePath,
        String language,
        String componentName,
        String moduleName,
        List<DependencyEdgeDto> outgoingDependencies,
        List<DependencyEdgeDto> incomingDependencies,
        List<FunctionCallDto> outgoingFunctionCalls,
        List<FunctionCallDto> incomingFunctionCalls,
        List<UnresolvedDependencyItemDto> unresolvedDependencies,
        List<UnresolvedCallItemDto> unresolvedCalls,
        DependencyMetricItemDto metrics
) {
}
