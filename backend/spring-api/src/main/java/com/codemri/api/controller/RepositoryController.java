package com.codemri.api.controller;

import com.codemri.api.dto.RepositoryDetailsResponse;
import com.codemri.api.dto.RepositoryStatusResponse;
import com.codemri.api.dto.RepositorySubmissionRequest;
import com.codemri.api.service.RepositoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/repositories")
public class RepositoryController {

    private final RepositoryService repositoryService;

    public RepositoryController(RepositoryService repositoryService) {
        this.repositoryService = repositoryService;
    }

    @PostMapping
    public ResponseEntity<RepositoryStatusResponse> submitRepository(
            @Valid @RequestBody RepositorySubmissionRequest request
    ) {
        RepositoryStatusResponse response = repositoryService.submitRepository(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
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
}
