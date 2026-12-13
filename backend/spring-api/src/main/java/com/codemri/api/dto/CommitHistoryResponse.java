package com.codemri.api.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CommitHistoryResponse(
        UUID repositoryId,
        UUID analysisRunId,
        int totalCommitsAnalysed,
        boolean shallowHistory,
        String historyNote,
        List<CommitItem> commits,
        List<FileChangeFrequencyItem> frequentlyModifiedFiles,
        List<CommitActivityItem> commitActivityOverTime
) {
    public record CommitItem(
            UUID id,
            String commitSha,
            String message,
            String authorName,
            String authorEmail,
            Instant committedAt,
            int filesChangedCount,
            int totalInsertions,
            int totalDeletions,
            List<CommitFileItem> files
    ) {
    }

    public record CommitFileItem(
            String filePath,
            int insertions,
            int deletions
    ) {
    }

    public record FileChangeFrequencyItem(
            String filePath,
            int changeCount,
            int totalInsertions,
            int totalDeletions
    ) {
    }

    public record CommitActivityItem(
            String date,
            int commitCount
    ) {
    }
}
