package com.codemri.api.controller;

import com.codemri.api.dto.AnalysisEngineHealthPayload;
import com.codemri.api.dto.AnalysisEngineResponse;
import com.codemri.api.service.AnalysisEngineClient;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RepositoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AnalysisEngineClient analysisEngineClient;

    @Test
    void submitRepositoryPersistsEntityAndQueriesStatusAndDetails() throws Exception {
        when(analysisEngineClient.triggerAnalysis(any())).thenReturn(Optional.of(
                new AnalysisEngineResponse(
                        "id-placeholder",
                        "https://github.com/spring-projects/spring-boot",
                        "spring-projects",
                        "spring-boot",
                        "NOT_IMPLEMENTED",
                        "foundation",
                        "Analysis request validated. The CodeMRI analysis pipeline is not yet implemented.",
                        List.of(),
                        List.of("ingestion", "parsers")
                )
        ));
        when(analysisEngineClient.checkHealth()).thenReturn(Optional.of(
                new AnalysisEngineHealthPayload(
                        "codemri-analysis-engine",
                        "UP",
                        "0.1.0",
                        "3.12.3",
                        "foundation",
                        Map.of("ingestion", "NOT_IMPLEMENTED", "parsers", "NOT_IMPLEMENTED")
                )
        ));

        MvcResult result = mockMvc.perform(post("/api/repositories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "repositoryUrl": "https://github.com/spring-projects/spring-boot"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.owner").value("spring-projects"))
                .andExpect(jsonPath("$.name").value("spring-boot"))
                .andExpect(jsonPath("$.status").value("PIPELINE_NOT_IMPLEMENTED"))
                .andReturn();

        JsonNode created = objectMapper.readTree(result.getResponse().getContentAsString());
        String id = created.get("id").asText();

        mockMvc.perform(get("/api/repositories/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.status").value("PIPELINE_NOT_IMPLEMENTED"));

        mockMvc.perform(get("/api/repositories/" + id + "/details"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pipelineStage").value("foundation"))
                .andExpect(jsonPath("$.pendingModules.length()").value(2));
    }

    @Test
    void submitRepositoryRejectsInvalidUrl() throws Exception {
        mockMvc.perform(post("/api/repositories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "repositoryUrl": "https://gitlab.com/org/repo"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }
}
