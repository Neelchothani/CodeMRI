package com.codemri.api.dto;

import java.util.List;
import java.util.UUID;

public record DependencyGraphResponse(
        UUID repositoryId,
        UUID analysisRunId,
        List<GraphNodeDto> nodes,
        List<GraphEdgeDto> edges,
        List<List<String>> stronglyConnectedComponents,
        List<List<String>> circularDependencyGroups
) {
    public record GraphNodeDto(
            String id,
            UUID fileId,
            String label,
            String nodeType,
            String language,
            String componentName,
            int inDegree,
            int outDegree,
            int fanIn,
            int fanOut,
            boolean isCircular
    ) {
    }

    public record GraphEdgeDto(
            String id,
            String source,
            String target,
            String relationshipType,
            String resolutionStatus,
            String language,
            String label,
            double confidence
    ) {
    }
}
