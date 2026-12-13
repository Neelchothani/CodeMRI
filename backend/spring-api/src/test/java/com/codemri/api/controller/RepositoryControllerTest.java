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
                        miningPayload,
                        null,
                        null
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

    @Test
    void submitRepositoryPersistsAndExposesPhase3DependencyAndArchitectureIntelligence() throws Exception {
        Instant t1 = Instant.now().minusSeconds(60);
        when(gitHubApiClient.fetchRepositoryMetadata("acme", "service-demo"))
                .thenReturn(new GitHubRepositoryMetadata(
                        "acme",
                        "service-demo",
                        "https://github.com/acme/service-demo",
                        "Service Demo",
                        "main",
                        "Python",
                        10, 2, 1, 500L,
                        Instant.parse("2025-01-01T00:00:00Z"),
                        t1
                ));

        AnalysisEngineResponse firstRunResponse = buildPhase3Response(
                t1,
                "src/controllers/api.py",
                "src/services/user_service.py",
                "fastapi",
                "missing.helper",
                "fetch_user",
                "controllers",
                "Controller"
        );
        when(analysisEngineClient.triggerIngestion(any()))
                .thenReturn(AnalysisEngineCallResult.success(firstRunResponse));

        MvcResult createdResult = mockMvc.perform(post("/api/repositories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"repositoryUrl\": \"https://github.com/acme/service-demo\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ANALYSED"))
                .andReturn();

        String repoId = objectMapper.readTree(createdResult.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(get("/api/repositories/" + repoId + "/analysis-status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dependencyStatus").value("READY"))
                .andExpect(jsonPath("$.architectureStatus").value("READY"));

        MvcResult archRes = mockMvc.perform(get("/api/repositories/" + repoId + "/architecture"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalComponents").value(2))
                .andExpect(jsonPath("$.internalDependencyCount").value(1))
                .andExpect(jsonPath("$.externalDependencyCount").value(1))
                .andExpect(jsonPath("$.unresolvedDependencyCount").value(1))
                .andExpect(jsonPath("$.classificationCounts.Controller").value(1))
                .andExpect(jsonPath("$.classificationCounts.Service").value(1))
                .andReturn();

        String firstComponentId = objectMapper.readTree(archRes.getResponse().getContentAsString())
                .get("components").get(0).get("id").asText();

        mockMvc.perform(get("/api/repositories/" + repoId + "/components"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(get("/api/repositories/" + repoId + "/components/" + firstComponentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.supportingEvidence.length()").value(1))
                .andExpect(jsonPath("$.files.length()").value(1));

        mockMvc.perform(get("/api/repositories/" + repoId + "/dependencies?language=Python"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCount").value(2))
                .andExpect(jsonPath("$.internalCount").value(1))
                .andExpect(jsonPath("$.externalCount").value(1));

        mockMvc.perform(get("/api/repositories/" + repoId + "/dependencies/graph?relationshipType=FUNCTION_CALL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.edges.length()").value(1))
                .andExpect(jsonPath("$.edges[0].relationshipType").value("FUNCTION_CALL"));

        MvcResult filesRes = mockMvc.perform(get("/api/repositories/" + repoId + "/files"))
                .andExpect(status().isOk())
                .andReturn();
        String controllerFileId = objectMapper.readTree(filesRes.getResponse().getContentAsString()).get(0).get("id").asText();

        mockMvc.perform(get("/api/repositories/" + repoId + "/files/" + controllerFileId + "/dependencies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.outgoingDependencies.length()").value(2))
                .andExpect(jsonPath("$.outgoingFunctionCalls.length()").value(1))
                .andExpect(jsonPath("$.unresolvedDependencies.length()").value(1))
                .andExpect(jsonPath("$.metrics.fanOut").value(1));

        mockMvc.perform(get("/api/repositories/" + repoId + "/function-calls"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resolvedCrossFileCount").value(1))
                .andExpect(jsonPath("$.totalUnresolved").value(1));

        mockMvc.perform(get("/api/repositories/" + repoId + "/dependency-metrics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fileMetrics.length()").value(2))
                .andExpect(jsonPath("$.circularFileCount").value(2));

        mockMvc.perform(get("/api/repositories/" + repoId + "/unresolved-dependencies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unresolvedImportCount").value(1))
                .andExpect(jsonPath("$.unresolvedCallCount").value(1));

        // Re-analysis run isolation: verify run 2 replaces what the endpoints serve for this repository
        Instant t2 = t1.plusSeconds(30);
        AnalysisEngineResponse secondRunResponse = buildPhase3Response(
                t2,
                "src/routes/v2_api.py",
                "src/services/v2_service.py",
                "pydantic",
                "missing.v2",
                "fetch_v2",
                "routes",
                "Presentation"
        );
        when(analysisEngineClient.triggerIngestion(any()))
                .thenReturn(AnalysisEngineCallResult.success(secondRunResponse));

        mockMvc.perform(post("/api/repositories/" + repoId + "/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"historyDepth\": 50}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/repositories/" + repoId + "/dependencies?resolutionStatus=INTERNAL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCount").value(1))
                .andExpect(jsonPath("$.edges[0].sourceFilePath").value("src/routes/v2_api.py"));

        mockMvc.perform(get("/api/repositories/" + repoId + "/architecture"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.classificationCounts.Presentation").value(1))
                .andExpect(jsonPath("$.classificationCounts.Controller").doesNotExist());

        // Missing repository 404 check
        mockMvc.perform(get("/api/repositories/00000000-0000-0000-0000-000000000000/architecture"))
                .andExpect(status().isNotFound());
    }

    private AnalysisEngineResponse buildPhase3Response(
            Instant timestamp,
            String firstFile,
            String secondFile,
            String externalPkg,
            String unresolvedMod,
            String calleeFn,
            String firstCompName,
            String firstCompType
    ) {
        AnalysisEngineResponse.ParsingResultPayload parsing = new AnalysisEngineResponse.ParsingResultPayload(
                "READY",
                null,
                new AnalysisEngineResponse.ParsingSummaryPayload(
                        2, 2, 0, 0, 0,
                        80, 10, 0, 2, 3, 0,
                        Map.of("Python", 2),
                        Map.of()
                ),
                List.of(
                        new AnalysisEngineResponse.ParsedFilePayload(
                                firstFile, "Python", 40, 35, 5, 1, 0, 2, 0, false, null,
                                List.of(new AnalysisEngineResponse.CodeElementPayload(
                                        "FUNCTION:handle@5#0", null, "FUNCTION", "handle", "handle", 5, 25, true
                                )),
                                List.of(),
                                List.of()
                        ),
                        new AnalysisEngineResponse.ParsedFilePayload(
                                secondFile, "Python", 40, 35, 5, 1, 0, 1, 0, false, null,
                                List.of(new AnalysisEngineResponse.CodeElementPayload(
                                        "FUNCTION:" + calleeFn + "@5#0", null, "FUNCTION", calleeFn, calleeFn, 5, 25, true
                                )),
                                List.of(),
                                List.of()
                        )
                )
        );

        AnalysisEngineResponse.MiningResultPayload mining = new AnalysisEngineResponse.MiningResultPayload(
                "READY", null,
                new AnalysisEngineResponse.MiningSummaryPayload(1, 1, 0, 100, false, null),
                List.of(), List.of(), List.of(), List.of(), List.of()
        );

        AnalysisEngineResponse.DependencyResultPayload dependencies = new AnalysisEngineResponse.DependencyResultPayload(
                "READY",
                null,
                new AnalysisEngineResponse.DependencySummaryPayload(3, 1, 1, 1, 2, 0, 1, 0, 1, 1),
                List.of(
                        new AnalysisEngineResponse.DependencyEdgePayload(
                                firstFile, secondFile, secondFile, calleeFn,
                                "from ..services import " + calleeFn, "Python", "IMPORT", "INTERNAL",
                                0.95, "Resolved relative Python import", 1
                        ),
                        new AnalysisEngineResponse.DependencyEdgePayload(
                                firstFile, null, externalPkg, externalPkg,
                                "import " + externalPkg, "Python", "IMPORT", "EXTERNAL",
                                0.9, "External third-party package", 2
                        )
                ),
                List.of(
                        new AnalysisEngineResponse.UnresolvedDependencyPayload(
                                firstFile, unresolvedMod, "", "import " + unresolvedMod,
                                "Python", "IMPORT", "Target module not found in repository", 3
                        )
                ),
                List.of(
                        new AnalysisEngineResponse.FunctionCallPayload(
                                firstFile, "handle", secondFile, calleeFn,
                                "FUNCTION", "RESOLVED_CROSS_FILE", 0.9, "Imported symbol match", 10, 1
                        )
                ),
                List.of(
                        new AnalysisEngineResponse.UnresolvedCallPayload(
                                secondFile, calleeFn, "dynamic_dispatch()", "FUNCTION",
                                "Callee symbol not resolved", 15
                        )
                ),
                List.of(
                        new AnalysisEngineResponse.FileDependencyMetricsPayload(
                                firstFile, "Python", 0, 2, 1, 1, 1, 1, 1, 1, 0.5, 0.65, 1, true
                        ),
                        new AnalysisEngineResponse.FileDependencyMetricsPayload(
                                secondFile, "Python", 1, 0, 1, 1, 0, 0, 0, 0, 1.0, 0.5, 1, true
                        )
                ),
                new AnalysisEngineResponse.DependencyGraphPayload(
                        List.of(), List.of(),
                        List.of(List.of(firstFile, secondFile)),
                        List.of(List.of(firstFile, secondFile))
                )
        );

        AnalysisEngineResponse.ArchitectureResultPayload architecture = new AnalysisEngineResponse.ArchitectureResultPayload(
                "READY",
                null,
                List.of(
                        new AnalysisEngineResponse.ArchitectureComponentPayload(
                                firstCompName, firstCompType, 0.85,
                                List.of("Directory and symbol naming match " + firstCompType.toLowerCase()),
                                List.of(new AnalysisEngineResponse.ArchitectureModulePayload(firstCompName, List.of(firstFile))),
                                List.of(firstFile),
                                List.of("services"),
                                List.of(),
                                0, 1, 1, 1, 1, 1, 0.7, false
                        ),
                        new AnalysisEngineResponse.ArchitectureComponentPayload(
                                "services", "Service", 0.88,
                                List.of("Directory naming and business logic pattern match Service"),
                                List.of(new AnalysisEngineResponse.ArchitectureModulePayload("services", List.of(secondFile))),
                                List.of(secondFile),
                                List.of(),
                                List.of(firstCompName),
                                1, 0, 0, 0, 0, 1, 0.6, false
                        )
                ),
                Map.of(firstFile, firstCompName, secondFile, "services"),
                Map.of(firstFile, firstCompName, secondFile, "services"),
                Map.of(firstCompType, 1, "Service", 1),
                List.of()
        );

        return new AnalysisEngineResponse(
                "id-placeholder",
                "https://github.com/acme/service-demo",
                "acme",
                "service-demo",
                "ANALYSED",
                "phase-3-dependencies-architecture",
                "CLONED",
                "ws-phase3",
                "def1234567890",
                2,
                timestamp,
                timestamp,
                "Analysis complete.",
                List.of("ingestion", "parsers", "repository_mining", "dependencies", "architecture"),
                List.of("technical_debt", "evolution", "prediction"),
                Map.of("dependencies", "READY", "architecture", "READY"),
                parsing,
                mining,
                dependencies,
                architecture
        );
    }
}
