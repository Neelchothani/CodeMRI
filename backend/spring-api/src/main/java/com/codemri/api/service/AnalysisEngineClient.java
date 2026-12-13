package com.codemri.api.service;

import com.codemri.api.dto.AnalysisEngineHealthPayload;
import com.codemri.api.dto.AnalysisEngineRequest;
import com.codemri.api.dto.AnalysisEngineResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Optional;

@Service
public class AnalysisEngineClient {

    private static final Logger log = LoggerFactory.getLogger(AnalysisEngineClient.class);

    private final RestClient restClient;

    public AnalysisEngineClient(RestClient analysisEngineRestClient) {
        this.restClient = analysisEngineRestClient;
    }

    public Optional<AnalysisEngineHealthPayload> checkHealth() {
        try {
            AnalysisEngineHealthPayload payload = restClient.get()
                    .uri("/health")
                    .retrieve()
                    .body(AnalysisEngineHealthPayload.class);
            return Optional.ofNullable(payload);
        } catch (Exception ex) {
            log.warn("Analysis engine health check failed: {}", ex.getMessage());
            return Optional.empty();
        }
    }

    public Optional<AnalysisEngineResponse> triggerAnalysis(AnalysisEngineRequest request) {
        try {
            AnalysisEngineResponse response = restClient.post()
                    .uri("/analyze")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(AnalysisEngineResponse.class);
            return Optional.ofNullable(response);
        } catch (Exception ex) {
            log.warn("Failed to invoke analysis engine /analyze for {}: {}",
                    request.repositoryUrl(), ex.getMessage());
            return Optional.empty();
        }
    }
}
