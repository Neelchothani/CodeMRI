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
    void submitRepositoryPersistsPhase2CodeIntelligenceAndMiningResultsWithoutDuplicates() throws Exception {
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

        AnalysisEngineResponse.ParsingResultPayload parsingPayload = new AnalysisEngineResponse.ParsingResultPayload(
                "READY",
                null,
                new AnalysisEngineResponse.ParsingSummaryPayload(
                        12, 10, 2, 0, 0,
                        320, 40, 2, 5, 3, 1,
                        Map.of("Java", 8, "Python", 2),
                        Map.of("Markdown", 2)
                ),
                List.of(
                        new AnalysisEngineResponse.ParsedFilePayload(
                                "src/Main.java",
                                "Java",
                                40, 32, 4, 1, 1, 1, 0,
                                false,
                                null,
                                List.of(
                                        new AnalysisEngineResponse.CodeElementPayload(
                                                "CLASS:Main@3#0", null, "CLASS", "Main", "Main", 3, 38, false
                                        ),
                                        new AnalysisEngineResponse.CodeElementPayload(
                                                "METHOD:Main.run@5#1", "CLASS:Main@3#0", "METHOD", "run", "Main.run", 5, 18, false
                                        )
                                ),
                                List.of(
                                        new AnalysisEngineResponse.FileImportPayload(
                                                "java.util.List", "", "IMPORT", "import java.util.List;", 1
                                        )
                                ),
                                List.of()
                        )
                )
        );

        AnalysisEngineResponse.MiningResultPayload miningPayload = new AnalysisEngineResponse.MiningResultPayload(
                "READY",
                null,
                new AnalysisEngineResponse.MiningSummaryPayload(
                        2, 1, 1, 100, false, null
                ),
                List.of(
                        new AnalysisEngineResponse.ContributorPayload(
                                "Alice", "alice@example.com", 2, 50, 10, now.minusSeconds(3600), now
                        )
                ),
                List.of(
                        new AnalysisEngineResponse.CommitPayload(
                                "sha-111", "feat: add Main", "Alice", "alice@example.com", now.minusSeconds(120),
                                2, 40, 5,
                                List.of(
                                        new AnalysisEngineResponse.CommitFilePayload("src/Main.java", 30, 5),
                                        new AnalysisEngineResponse.CommitFilePayload("README.md", 10, 0)
                                )
                        ),
                        new AnalysisEngineResponse.CommitPayload(
                                "sha-222", "fix: refine Main", "Alice", "alice@example.com", now,
                                1, 5, 2,
                                List.of(
                                        new AnalysisEngineResponse.CommitFilePayload("src/Main.java", 5, 2)
                                )
                        )
                ),
                List.of(
                        new AnalysisEngineResponse.FileFrequencyPayload("src/Main.java", 2, 30, 5, now)
                ),
                List.of(
                        new AnalysisEngineResponse.CommitActivityPayload("2026-12-13", 2)
                ),
                List.of(
                        new AnalysisEngineResponse.CoChangePayload("README.md", "src/Main.java", 2, now.minusSeconds(3600), now)
                )
        );

        when(analysisEngineClient.triggerIngestion(any())).thenReturn(
                AnalysisEngineCallResult.success(new AnalysisEngineResponse(
                        "id-placeholder",
                        "https://github.com/spring-projects/spring-boot",
                        "spring-projects",
                        "spring-boot",
                        "ANALYSED",
                        "phase-2-intelligence",
                        "CLONED",
                        "ws-test-id",
                        "abc1234567890",
                        42,
                        now,
                        now,
                        "Ingested and analysed repository.",
                        List.of("ingestion", "parsers", "repository_mining"),
                        List.of("dependencies", "architecture"),
                        Map.of("ingestion", "READY", "parsers", "READY", "repository_mining", "READY"),
                        parsingPayload,
                        miningPayload
                ))
        );

        when(analysisEngineClient.checkHealth()).thenReturn(Optional.of(
                new AnalysisEngineHealthPayload(
                        "codemri-analysis-engine",
                        "UP",
                        "0.3.0",
                        "3.12.3",
                        "phase-2-intelligence",
                        Map.of("ingestion", "READY", "parsers", "READY", "repository_mining", "READY", "dependencies", "NOT_IMPLEMENTED")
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
                .andExpect(jsonPath("$.status").value("ANALYSED"))
                .andExpect(jsonPath("$.ingestionStatus").value("CLONED"))
                .andReturn();

        JsonNode created = objectMapper.readTree(result.getResponse().getContentAsString());
        String id = created.get("id").asText();

        mockMvc.perform(get("/api/repositories/" + id + "/analysis-status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.parserStatus").value("READY"))
                .andExpect(jsonPath("$.miningStatus").value("READY"));

        mockMvc.perform(get("/api/repositories/" + id + "/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalClasses").value(2))
                .andExpect(jsonPath("$.totalFunctions").value(5))
                .andExpect(jsonPath("$.totalCommitsAnalysed").value(2))
                .andExpect(jsonPath("$.languageDistribution.Java").value(8));

        MvcResult filesRes = mockMvc.perform(get("/api/repositories/" + id + "/files?language=Java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].filePath").value("src/Main.java"))
                .andReturn();

        String fileId = objectMapper.readTree(filesRes.getResponse().getContentAsString()).get(0).get("id").asText();

        mockMvc.perform(get("/api/repositories/" + id + "/files/" + fileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.elements.length()").value(2))
                .andExpect(jsonPath("$.elements[1].qualifiedName").value("Main.run"))
                .andExpect(jsonPath("$.imports[0].sourceModule").value("java.util.List"));

        mockMvc.perform(get("/api/repositories/" + id + "/commits"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.commits[0].commitSha").value("sha-222"))
                .andExpect(jsonPath("$.frequentlyModifiedFiles[0].filePath").value("src/Main.java"))
                .andExpect(jsonPath("$.frequentlyModifiedFiles[0].changeCount").value(2));

        mockMvc.perform(get("/api/repositories/" + id + "/contributors"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Alice"));

        mockMvc.perform(get("/api/repositories/" + id + "/co-changes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].fileA").value("README.md"))
                .andExpect(jsonPath("$[0].fileB").value("src/Main.java"))
                .andExpect(jsonPath("$[0].coChangeCount").value(2));

        // Re-running analysis for the same repo must not create duplicate commits or contributors
        mockMvc.perform(post("/api/repositories/" + id + "/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"historyDepth\": 200}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ANALYSED"));

        mockMvc.perform(get("/api/repositories/" + id + "/contributors"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/repositories/" + id + "/commits"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.commits.length()").value(2));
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
