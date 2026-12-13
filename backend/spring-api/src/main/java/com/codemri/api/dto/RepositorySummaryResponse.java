package com.codemri.api.dto;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record RepositorySummaryResponse(
        UUID repositoryId,
        UUID analysisRunId,
        String owner,
        String name,
        String status,
        String parserStatus,
        String miningStatus,
        int totalFilesScanned,
        int supportedFilesParsed,
        int unsupportedFilesCount,
        int skippedFilesCount,
        int syntaxErrorFilesCount,
        int totalLinesOfCode,
        int totalCommentLines,
        int totalClasses,
        int totalFunctions,
        int totalImports,
        int totalExports,
        int totalCommitsAnalysed,
        int uniqueContributors,
        int totalCoChangePairs,
        boolean shallowHistory,
        String historyNote,
        Map<String, Integer> languageDistribution,
        Map<String, Integer> unsupportedLanguages,
        Instant startedAt,
        Instant completedAt
) {
}
