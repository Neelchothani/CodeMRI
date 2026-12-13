package com.codemri.api.controller;

import com.codemri.api.dto.AnalysisEngineHealthPayload;
import com.codemri.api.service.AnalysisEngineClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;
import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class HealthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AnalysisEngineClient analysisEngineClient;

    @Test
    void healthEndpointReturnsUpWhenDatabaseAndEngineRespond() throws Exception {
        when(analysisEngineClient.checkHealth()).thenReturn(Optional.of(
                new AnalysisEngineHealthPayload(
                        "codemri-analysis-engine",
                        "UP",
                        "0.1.0",
                        "3.12.3",
                        "foundation",
                        Map.of("ingestion", "NOT_IMPLEMENTED")
                )
        ));

        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.service").value("codemri-spring-api"))
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.database.status").value("UP"))
                .andExpect(jsonPath("$.analysisEngine.status").value("UP"))
                .andExpect(jsonPath("$.analysisEngine.pipelineStage").value("foundation"));
    }

    @Test
    void healthEndpointReportsEngineDownWhenUnreachable() throws Exception {
        when(analysisEngineClient.checkHealth()).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.database.status").value("UP"))
                .andExpect(jsonPath("$.analysisEngine.status").value("DOWN"));
    }
}
