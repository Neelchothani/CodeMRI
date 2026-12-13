package com.codemri.api.dto;

import java.util.List;

public record AnalysisEngineResponse(
        String repositoryId,
        String repositoryUrl,
        String owner,
        String name,
        String status,
        String pipelineStage,
        String message,
        List<String> implementedModules,
        List<String> pendingModules
) {
}
