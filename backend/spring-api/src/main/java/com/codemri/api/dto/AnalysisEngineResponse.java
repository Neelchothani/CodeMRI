package com.codemri.api.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AnalysisEngineResponse(
        String repositoryId,
        String repositoryUrl,
        String owner,
        String name,
        String status,
        String pipelineStage,
        String ingestionStatus,
        String workspaceReference,
        String clonedCommitSha,
        Integer ingestedFileCount,
        Instant ingestionStartedAt,
        Instant ingestionCompletedAt,
        String message,
        List<String> implementedModules,
        List<String> pendingModules,
        Map<String, String> moduleStatuses,
        ParsingResultPayload parsing,
        MiningResultPayload mining
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ParsingResultPayload(
            String status,
            String errorMessage,
            ParsingSummaryPayload summary,
            List<ParsedFilePayload> files
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ParsingSummaryPayload(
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
            Map<String, Integer> languageDistribution,
            Map<String, Integer> unsupportedLanguages
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ParsedFilePayload(
            String filePath,
            String language,
            int lineCount,
            int codeLines,
            int commentLines,
            int functionCount,
            int classCount,
            int importCount,
            int exportCount,
            boolean hasSyntaxErrors,
            String parseErrorMessage,
            List<CodeElementPayload> elements,
            List<FileImportPayload> imports,
            List<FileExportPayload> exports
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CodeElementPayload(
            String elementKey,
            String parentKey,
            String elementType,
            String name,
            String qualifiedName,
            int startLine,
            int endLine,
            boolean isExported
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record FileImportPayload(
            String sourceModule,
            String importedSymbols,
            String importKind,
            String rawStatement,
            int lineNumber
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record FileExportPayload(
            String exportName,
            String exportKind,
            String sourceModule,
            int lineNumber
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record MiningResultPayload(
            String status,
            String errorMessage,
            MiningSummaryPayload summary,
            List<ContributorPayload> contributors,
            List<CommitPayload> commits,
            List<FileFrequencyPayload> mostFrequentlyModifiedFiles,
            List<CommitActivityPayload> commitActivityOverTime,
            List<CoChangePayload> coChangeRelationships
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record MiningSummaryPayload(
            int totalCommitsAnalysed,
            int uniqueContributors,
            int totalCoChangePairs,
            int historyDepthRequested,
            boolean isShallowHistory,
            String historyNote
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ContributorPayload(
            String name,
            String email,
            int commitCount,
            int totalInsertions,
            int totalDeletions,
            Instant firstCommitAt,
            Instant lastCommitAt
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CommitPayload(
            String commitSha,
            String message,
            String authorName,
            String authorEmail,
            Instant committedAt,
            int filesChangedCount,
            int totalInsertions,
            int totalDeletions,
            List<CommitFilePayload> files
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CommitFilePayload(
            String filePath,
            int insertions,
            int deletions
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record FileFrequencyPayload(
            String filePath,
            int changeCount,
            int totalInsertions,
            int totalDeletions,
            Instant lastModifiedAt
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CommitActivityPayload(
            String date,
            int commitCount
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CoChangePayload(
            String fileA,
            String fileB,
            int coChangeCount,
            Instant firstSeenAt,
            Instant lastSeenAt
    ) {
    }
}
