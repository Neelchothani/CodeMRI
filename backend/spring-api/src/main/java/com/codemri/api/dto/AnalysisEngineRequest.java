package com.codemri.api.dto;

public record AnalysisEngineRequest(
        String repositoryId,
        String repositoryUrl,
        String owner,
        String name,
        String defaultBranch,
        Integer historyDepth,
        boolean fullHistory
) {
    public AnalysisEngineRequest(
            String repositoryId,
            String repositoryUrl,
            String owner,
            String name,
            String defaultBranch
    ) {
        this(repositoryId, repositoryUrl, owner, name, defaultBranch, null, false);
    }
}
