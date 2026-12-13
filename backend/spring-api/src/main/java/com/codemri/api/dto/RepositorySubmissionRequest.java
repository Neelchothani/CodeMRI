package com.codemri.api.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RepositorySubmissionRequest(
        @NotBlank(message = "repositoryUrl is required")
        @Size(max = 512, message = "repositoryUrl must not exceed 512 characters")
        String repositoryUrl,
        @Min(value = 1, message = "historyDepth must be at least 1")
        @Max(value = 5000, message = "historyDepth must not exceed 5000")
        Integer historyDepth,
        Boolean fullHistory
) {
    public RepositorySubmissionRequest(String repositoryUrl) {
        this(repositoryUrl, null, Boolean.FALSE);
    }
}
