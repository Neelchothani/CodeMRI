package com.codemri.api.dto;

import java.time.Instant;

public record GitHubRepositoryMetadata(
        String owner,
        String name,
        String canonicalUrl,
        String description,
        String defaultBranch,
        String primaryLanguage,
        Integer starsCount,
        Integer forksCount,
        Integer openIssuesCount,
        Long sizeKb,
        Instant repoCreatedAt,
        Instant repoUpdatedAt
) {
}
