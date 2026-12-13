package com.codemri.api.dto;

import java.time.Instant;
import java.util.UUID;

public record ContributorResponse(
        UUID id,
        String name,
        String email,
        int commitCount,
        int totalInsertions,
        int totalDeletions,
        Instant firstCommitAt,
        Instant lastCommitAt
) {
}
