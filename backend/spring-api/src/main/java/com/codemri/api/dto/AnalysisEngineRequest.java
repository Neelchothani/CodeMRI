package com.codemri.api.dto;

import java.util.List;

public record AnalysisEngineRequest(
        String repositoryId,
        String repositoryUrl,
        String owner,
        String name
) {
}
