package com.codemri.api.dto;

import java.time.Instant;

public record HealthResponse(
        String service,
        String status,
        Instant timestamp,
        DatabaseHealth database,
        AnalysisEngineHealth analysisEngine
) {
    public record DatabaseHealth(
            String status,
            String provider
    ) {
    }

    public record AnalysisEngineHealth(
            String status,
            String url,
            String pipelineStage
    ) {
    }
}
