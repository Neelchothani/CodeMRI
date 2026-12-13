package com.codemri.api.service;

import com.codemri.api.config.AnalysisEngineProperties;
import com.codemri.api.dto.AnalysisEngineHealthPayload;
import com.codemri.api.dto.HealthResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;

@Service
public class HealthService {

    private final JdbcTemplate jdbcTemplate;
    private final AnalysisEngineClient analysisEngineClient;
    private final AnalysisEngineProperties engineProperties;

    public HealthService(
            JdbcTemplate jdbcTemplate,
            AnalysisEngineClient analysisEngineClient,
            AnalysisEngineProperties engineProperties
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.analysisEngineClient = analysisEngineClient;
        this.engineProperties = engineProperties;
    }

    public HealthResponse getHealthStatus() {
        HealthResponse.DatabaseHealth dbHealth = checkDatabase();
        HealthResponse.AnalysisEngineHealth engineHealth = checkAnalysisEngine();

        String overallStatus = "UP".equals(dbHealth.status()) ? "UP" : "DEGRADED";

        return new HealthResponse(
                "codemri-spring-api",
                overallStatus,
                Instant.now(),
                dbHealth,
                engineHealth
        );
    }

    private HealthResponse.DatabaseHealth checkDatabase() {
        try {
            Integer result = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            boolean healthy = result != null && result == 1;
            return new HealthResponse.DatabaseHealth(
                    healthy ? "UP" : "DOWN",
                    "PostgreSQL"
            );
        } catch (Exception ex) {
            return new HealthResponse.DatabaseHealth("DOWN", "PostgreSQL");
        }
    }

    private HealthResponse.AnalysisEngineHealth checkAnalysisEngine() {
        Optional<AnalysisEngineHealthPayload> payload = analysisEngineClient.checkHealth();
        if (payload.isPresent() && "UP".equalsIgnoreCase(payload.get().status())) {
            return new HealthResponse.AnalysisEngineHealth(
                    "UP",
                    engineProperties.baseUrl(),
                    payload.get().pipelineStage()
            );
        }
        return new HealthResponse.AnalysisEngineHealth(
                "DOWN",
                engineProperties.baseUrl(),
                "unreachable"
        );
    }
}
