package com.codemri.api.dto;

import java.util.Map;

public record AnalysisEngineHealthPayload(
        String service,
        String status,
        String version,
        String pythonVersion,
        String pipelineStage,
        Map<String, String> modules
) {
}
