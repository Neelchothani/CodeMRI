package com.codemri.api.dto;

public record AnalysisEngineRequest(
        String repositoryId,
        String repositoryUrl,
        String owner,
        String name,
        String defaultBranch
) {
}
