package com.codemri.api.service;

import com.codemri.api.dto.AnalysisEngineCallResult;
import com.codemri.api.dto.AnalysisEngineHealthPayload;
import com.codemri.api.dto.AnalysisEngineRequest;
import com.codemri.api.dto.AnalysisEngineResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.util.Optional;

@Service
public class AnalysisEngineClient {

    private static final Logger log = LoggerFactory.getLogger(AnalysisEngineClient.class);

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public AnalysisEngineClient(RestClient analysisEngineRestClient, ObjectMapper objectMapper) {
        this.restClient = analysisEngineRestClient;
        this.objectMapper = objectMapper;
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

    public AnalysisEngineCallResult triggerIngestion(AnalysisEngineRequest request) {
        try {
            AnalysisEngineResponse response = restClient.post()
                    .uri("/analyze")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(AnalysisEngineResponse.class);
            if (response == null) {
                return AnalysisEngineCallResult.failed(502, "Analysis engine returned an empty response.");
            }
            return AnalysisEngineCallResult.success(response);
        } catch (HttpStatusCodeException ex) {
            String detail = extractDetail(ex.getResponseBodyAsString(), ex.getStatusCode().value());
            log.warn("Analysis engine returned HTTP {} for {}: {}",
                    ex.getStatusCode().value(), request.repositoryUrl(), detail);
            return AnalysisEngineCallResult.failed(ex.getStatusCode().value(), detail);
        } catch (ResourceAccessException ex) {
            log.warn("Analysis engine unreachable for {}: {}", request.repositoryUrl(), ex.getMessage());
            return AnalysisEngineCallResult.unreachable(
                    "Python analysis engine is currently unreachable."
            );
        } catch (Exception ex) {
            log.warn("Unexpected error invoking analysis engine for {}: {}",
                    request.repositoryUrl(), ex.getMessage());
            return AnalysisEngineCallResult.failed(502, "Failed to invoke Python analysis engine.");
        }
    }

    public Optional<AnalysisEngineResponse> triggerAnalysis(AnalysisEngineRequest request) {
        AnalysisEngineCallResult result = triggerIngestion(request);
        return result.outcome() == AnalysisEngineCallResult.Outcome.SUCCESS
                ? Optional.ofNullable(result.response())
                : Optional.empty();
    }

    private String extractDetail(String body, int statusCode) {
        if (body != null && !body.isBlank()) {
            try {
                JsonNode node = objectMapper.readTree(body);
                if (node.hasNonNull("detail")) {
                    return node.get("detail").asText();
                }
                if (node.hasNonNull("message")) {
                    return node.get("message").asText();
                }
            } catch (Exception ignored) {
                // Fall back to default error message
            }
        }
        return "Analysis engine failed with HTTP status " + statusCode + ".";
    }
}
