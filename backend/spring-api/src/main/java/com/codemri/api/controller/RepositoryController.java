package com.codemri.api.controller;

import com.codemri.api.dto.AnalysisStatusResponse;
import com.codemri.api.dto.ArchitectureComponentDetailResponse;
import com.codemri.api.dto.ArchitectureComponentSummaryDto;
import com.codemri.api.dto.ArchitectureOverviewResponse;
import com.codemri.api.dto.CoChangeResponse;
import com.codemri.api.dto.CommitHistoryResponse;
import com.codemri.api.dto.ContributorResponse;
import com.codemri.api.dto.DependencyGraphResponse;
import com.codemri.api.dto.DependencyListResponse;
import com.codemri.api.dto.DependencyMetricsResponse;
import com.codemri.api.dto.FileDependencyDetailsResponse;
import com.codemri.api.dto.FunctionCallsResponse;
import com.codemri.api.dto.ReanalyzeRequest;
import com.codemri.api.dto.RepositoryDetailsResponse;
import com.codemri.api.dto.RepositoryStatusResponse;
import com.codemri.api.dto.RepositorySubmissionRequest;
import com.codemri.api.dto.RepositorySummaryResponse;
import com.codemri.api.dto.SourceFileStructureResponse;
import com.codemri.api.dto.SourceFileSummaryResponse;
import com.codemri.api.dto.UnresolvedDependenciesResponse;
import com.codemri.api.service.ArchitectureDependencyService;
import com.codemri.api.service.RepositoryIntelligenceService;
import com.codemri.api.service.RepositoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/repositories")
public class RepositoryController {

    private final RepositoryService repositoryService;
    private final RepositoryIntelligenceService intelligenceService;
    private final ArchitectureDependencyService architectureDependencyService;

    public RepositoryController(
            RepositoryService repositoryService,
            RepositoryIntelligenceService intelligenceService,
            ArchitectureDependencyService architectureDependencyService
    ) {
        this.repositoryService = repositoryService;
        this.intelligenceService = intelligenceService;
        this.architectureDependencyService = architectureDependencyService;
    }

    @PostMapping
    public ResponseEntity<RepositoryStatusResponse> submitRepository(
            @Valid @RequestBody RepositorySubmissionRequest request
    ) {
        RepositoryStatusResponse response = repositoryService.submitRepository(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/{id}/analyze")
    public ResponseEntity<RepositoryStatusResponse> reanalyzeRepository(
            @PathVariable UUID id,
            @Valid @RequestBody(required = false) ReanalyzeRequest request
    ) {
        return ResponseEntity.ok(repositoryService.reanalyzeRepository(id, request));
    }

    @GetMapping
    public ResponseEntity<List<RepositoryStatusResponse>> listRepositories() {
        return ResponseEntity.ok(repositoryService.listRepositories());
    }

    @GetMapping("/{id}")
    public ResponseEntity<RepositoryStatusResponse> getRepositoryStatus(@PathVariable UUID id) {
        return ResponseEntity.ok(repositoryService.getRepositoryStatus(id));
    }

    @GetMapping("/{id}/details")
    public ResponseEntity<RepositoryDetailsResponse> getRepositoryDetails(@PathVariable UUID id) {
        return ResponseEntity.ok(repositoryService.getRepositoryDetails(id));
    }

    @GetMapping("/{id}/analysis-status")
    public ResponseEntity<AnalysisStatusResponse> getAnalysisStatus(@PathVariable UUID id) {
        return ResponseEntity.ok(intelligenceService.getAnalysisStatus(id));
    }

    @GetMapping("/{id}/summary")
    public ResponseEntity<RepositorySummaryResponse> getCodeSummary(@PathVariable UUID id) {
        return ResponseEntity.ok(intelligenceService.getCodeSummary(id));
    }

    @GetMapping("/{id}/files")
    public ResponseEntity<List<SourceFileSummaryResponse>> getFileStructure(
            @PathVariable UUID id,
            @RequestParam(required = false) String language,
            @RequestParam(required = false) String search
    ) {
        return ResponseEntity.ok(intelligenceService.getFileStructure(id, language, search));
    }

    @GetMapping("/{id}/files/{fileId}")
    public ResponseEntity<SourceFileStructureResponse> getFileDetails(
            @PathVariable UUID id,
            @PathVariable UUID fileId
    ) {
        return ResponseEntity.ok(intelligenceService.getFileDetails(id, fileId));
    }

    @GetMapping("/{id}/commits")
    public ResponseEntity<CommitHistoryResponse> getCommitHistory(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "50") int limit
    ) {
        return ResponseEntity.ok(intelligenceService.getCommitHistory(id, limit));
    }

    @GetMapping("/{id}/contributors")
    public ResponseEntity<List<ContributorResponse>> getContributors(@PathVariable UUID id) {
        return ResponseEntity.ok(intelligenceService.getContributors(id));
    }

    @GetMapping("/{id}/co-changes")
    public ResponseEntity<List<CoChangeResponse>> getCoChanges(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "50") int limit
    ) {
        return ResponseEntity.ok(intelligenceService.getCoChanges(id, limit));
    }

    @GetMapping("/{id}/architecture")
    public ResponseEntity<ArchitectureOverviewResponse> getArchitectureOverview(@PathVariable UUID id) {
        return ResponseEntity.ok(architectureDependencyService.getArchitectureOverview(id));
    }

    @GetMapping("/{id}/components")
    public ResponseEntity<List<ArchitectureComponentSummaryDto>> listComponents(@PathVariable UUID id) {
        return ResponseEntity.ok(architectureDependencyService.listComponents(id));
    }

    @GetMapping("/{id}/components/{componentId}")
    public ResponseEntity<ArchitectureComponentDetailResponse> getComponentDetails(
            @PathVariable UUID id,
            @PathVariable UUID componentId
    ) {
        return ResponseEntity.ok(architectureDependencyService.getComponentDetails(id, componentId));
    }

    @GetMapping("/{id}/dependencies")
    public ResponseEntity<DependencyListResponse> getDependencies(
            @PathVariable UUID id,
            @RequestParam(required = false) String language,
            @RequestParam(required = false) String resolutionStatus
    ) {
        return ResponseEntity.ok(architectureDependencyService.getDependencies(id, language, resolutionStatus));
    }

    @GetMapping("/{id}/dependencies/graph")
    public ResponseEntity<DependencyGraphResponse> getDependencyGraph(
            @PathVariable UUID id,
            @RequestParam(required = false) String language,
            @RequestParam(required = false) String relationshipType
    ) {
        return ResponseEntity.ok(architectureDependencyService.getDependencyGraph(id, language, relationshipType));
    }

    @GetMapping("/{id}/files/{fileId}/dependencies")
    public ResponseEntity<FileDependencyDetailsResponse> getFileDependencies(
            @PathVariable UUID id,
            @PathVariable UUID fileId
    ) {
        return ResponseEntity.ok(architectureDependencyService.getFileDependencies(id, fileId));
    }

    @GetMapping("/{id}/function-calls")
    public ResponseEntity<FunctionCallsResponse> getFunctionCalls(
            @PathVariable UUID id,
            @RequestParam(required = false) String resolutionStatus
    ) {
        return ResponseEntity.ok(architectureDependencyService.getFunctionCalls(id, resolutionStatus));
    }

    @GetMapping("/{id}/dependency-metrics")
    public ResponseEntity<DependencyMetricsResponse> getDependencyMetrics(@PathVariable UUID id) {
        return ResponseEntity.ok(architectureDependencyService.getDependencyMetrics(id));
    }

    @GetMapping("/{id}/unresolved-dependencies")
    public ResponseEntity<UnresolvedDependenciesResponse> getUnresolvedDependencies(@PathVariable UUID id) {
        return ResponseEntity.ok(architectureDependencyService.getUnresolvedDependencies(id));
    }
}
