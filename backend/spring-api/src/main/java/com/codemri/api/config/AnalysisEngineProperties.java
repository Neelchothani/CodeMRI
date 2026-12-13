package com.codemri.api.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "codemri.analysis-engine")
public record AnalysisEngineProperties(
        String baseUrl,
        int timeoutMs
) {
    public AnalysisEngineProperties {
        if (baseUrl == null || baseUrl.isBlank()) {
            baseUrl = "http://localhost:8000";
        }
        if (timeoutMs <= 0) {
            timeoutMs = 5000;
        }
    }
}
