package com.codemri.api.controller;

import com.codemri.api.dto.AnalysisEngineCallResult;
import com.codemri.api.dto.AnalysisEngineHealthPayload;
import com.codemri.api.dto.AnalysisEngineResponse;
import com.codemri.api.dto.GitHubRepositoryMetadata;
import com.codemri.api.exception.ExternalServiceException;
import com.codemri.api.exception.GitHubRateLimitException;
import com.codemri.api.exception.RepositoryNotFoundOnGitHubException;
import com.codemri.api.service.AnalysisEngineClient;
import com.codemri.api.service.GitHubApiClient;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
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

    @MockitoBean
    private GitHubApiClient gitHubApiClient;

    @Test
    void submitRepositoryFetchesMetadataPersistsAndIngests() throws Exception {
        Instant now = Instant.now();
        when(gitHubApiClient.fetchRepositoryMetadata("spring-projects", "spring-boot"))
                .thenReturn(new GitHubRepositoryMetadata(
                        "spring-projects",
                        "spring-boot",
                        "https://github.com/spring-projects/spring-boot",
                        "Spring Boot",
                        "main",
                        "Java",
                        76000,
                        41000,
                        450,
                        120000L,
                        Instant.parse("2012-10-19T15:02:57Z"),
                        now
                ));

        when(analysisEngineClient.triggerIngestion(any())).thenReturn(
                AnalysisEngineCallResult.success(new AnalysisEngineResponse(
                        "id-placeholder",
                        "https://github.com/spring-projects/spring-boot",
                        "spring-projects",
                        "spring-boot",
                        "INGESTED",
                        "phase-1-ingestion",
                        "CLONED",
                        "ws-test-id",
                        "abc1234567890",
                        42,
                        now,
                        now,
                        "Repository cloned cleanly.",
                        List.of("ingestion"),
                        List.of("parsers", "repository_mining")
                ))
        );

        when(analysisEngineClient.checkHealth()).thenReturn(Optional.of(
                new AnalysisEngineHealthPayload(
                        "codemri-analysis-engine",
                        "UP",
                        "0.2.0",
                        "3.12.3",
                        "phase-1-ingestion",
                        Map.of("ingestion", "READY", "parsers", "NOT_IMPLEMENTED")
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
                .andExpect(jsonPath("$.status").value("INGESTED"))
                .andExpect(jsonPath("$.ingestionStatus").value("CLONED"))
                .andExpect(jsonPath("$.primaryLanguage").value("Java"))
                .andExpect(jsonPath("$.defaultBranch").value("main"))
                .andExpect(jsonPath("$.starsCount").value(76000))
                .andExpect(jsonPath("$.workspaceReference").value("ws-test-id"))
                .andExpect(jsonPath("$.clonedCommitSha").value("abc1234567890"))
                .andExpect(jsonPath("$.ingestedFileCount").value(42))
                .andReturn();

        JsonNode created = objectMapper.readTree(result.getResponse().getContentAsString());
        String id = created.get("id").asText();

        mockMvc.perform(get("/api/repositories/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.status").value("INGESTED"))
                .andExpect(jsonPath("$.ingestionStatus").value("CLONED"));

        mockMvc.perform(get("/api/repositories/" + id + "/details"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pipelineStage").value("phase-1-ingestion"))
                .andExpect(jsonPath("$.implementedModules[0]").value("ingestion"))
                .andExpect(jsonPath("$.pendingModules.length()").value(1));
    }

    @Test
    void submitRepositoryRejectsInvalidAndEmptyUrls() throws Exception {
        mockMvc.perform(post("/api/repositories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "repositoryUrl": "https://gitlab.com/org/repo"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(post("/api/repositories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "repositoryUrl": "   "
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(post("/api/repositories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "repositoryUrl": "https://github.com/octocat/../secret"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void submitRepositoryReturns404ForNonExistentGitHubRepo() throws Exception {
        when(gitHubApiClient.fetchRepositoryMetadata("octocat", "missing-repo-xyz"))
                .thenThrow(new RepositoryNotFoundOnGitHubException("Repository not found on GitHub."));

        mockMvc.perform(post("/api/repositories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "repositoryUrl": "https://github.com/octocat/missing-repo-xyz"
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void submitRepositoryReturns429OnGitHubRateLimit() throws Exception {
        when(gitHubApiClient.fetchRepositoryMetadata("octocat", "Hello-World"))
                .thenThrow(new GitHubRateLimitException("GitHub API rate limit exceeded."));

        mockMvc.perform(post("/api/repositories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "repositoryUrl": "https://github.com/octocat/Hello-World"
                                }
                                """))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.status").value(429));
    }

    @Test
    void submitRepositoryReturns503OnGitHubNetworkFailure() throws Exception {
        when(gitHubApiClient.fetchRepositoryMetadata("octocat", "Hello-World"))
                .thenThrow(new ExternalServiceException(HttpStatus.SERVICE_UNAVAILABLE, "Unable to reach GitHub API."));

        mockMvc.perform(post("/api/repositories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "repositoryUrl": "https://github.com/octocat/Hello-World"
                                }
                                """))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503));
    }
}
