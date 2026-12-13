package com.codemri.api.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "analysis_runs")
public class AnalysisRunEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "repository_id", nullable = false)
    private UUID repositoryId;

    @Column(name = "status", nullable = false, length = 64)
    private String status;

    @Column(name = "parser_status", nullable = false, length = 64)
    private String parserStatus;

    @Column(name = "mining_status", nullable = false, length = 64)
    private String miningStatus;

    @Column(name = "dependency_status", nullable = false, length = 64)
    private String dependencyStatus = "NOT_IMPLEMENTED";

    @Column(name = "architecture_status", nullable = false, length = 64)
    private String architectureStatus = "NOT_IMPLEMENTED";

    @Column(name = "history_depth_requested")
    private Integer historyDepthRequested;

    @Column(name = "is_shallow_history", nullable = false)
    private boolean shallowHistory;

    @Column(name = "history_note", columnDefinition = "TEXT")
    private String historyNote;

    @Column(name = "total_files_scanned", nullable = false)
    private int totalFilesScanned;

    @Column(name = "supported_files_parsed", nullable = false)
    private int supportedFilesParsed;

    @Column(name = "unsupported_files_count", nullable = false)
    private int unsupportedFilesCount;

    @Column(name = "skipped_files_count", nullable = false)
    private int skippedFilesCount;

    @Column(name = "syntax_error_files_count", nullable = false)
    private int syntaxErrorFilesCount;

    @Column(name = "total_lines_of_code", nullable = false)
    private int totalLinesOfCode;

    @Column(name = "total_comment_lines", nullable = false)
    private int totalCommentLines;

    @Column(name = "total_classes", nullable = false)
    private int totalClasses;

    @Column(name = "total_functions", nullable = false)
    private int totalFunctions;

    @Column(name = "total_imports", nullable = false)
    private int totalImports;

    @Column(name = "total_exports", nullable = false)
    private int totalExports;

    @Column(name = "total_commits_analysed", nullable = false)
    private int totalCommitsAnalysed;

    @Column(name = "unique_contributors_count", nullable = false)
    private int uniqueContributorsCount;

    @Column(name = "total_co_change_pairs", nullable = false)
    private int totalCoChangePairs;

    @Column(name = "total_internal_dependencies", nullable = false)
    private int totalInternalDependencies;

    @Column(name = "total_external_dependencies", nullable = false)
    private int totalExternalDependencies;

    @Column(name = "total_unresolved_dependencies", nullable = false)
    private int totalUnresolvedDependencies;

    @Column(name = "total_function_calls", nullable = false)
    private int totalFunctionCalls;

    @Column(name = "total_unresolved_calls", nullable = false)
    private int totalUnresolvedCalls;

    @Column(name = "total_components", nullable = false)
    private int totalComponents;

    @Column(name = "circular_dependency_count", nullable = false)
    private int circularDependencyCount;

    @Column(name = "language_distribution_json", columnDefinition = "TEXT")
    private String languageDistributionJson;

    @Column(name = "unsupported_languages_json", columnDefinition = "TEXT")
    private String unsupportedLanguagesJson;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getRepositoryId() {
        return repositoryId;
    }

    public void setRepositoryId(UUID repositoryId) {
        this.repositoryId = repositoryId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getParserStatus() {
        return parserStatus;
    }

    public void setParserStatus(String parserStatus) {
        this.parserStatus = parserStatus;
    }

    public String getMiningStatus() {
        return miningStatus;
    }

    public void setMiningStatus(String miningStatus) {
        this.miningStatus = miningStatus;
    }

    public Integer getHistoryDepthRequested() {
        return historyDepthRequested;
    }

    public void setHistoryDepthRequested(Integer historyDepthRequested) {
        this.historyDepthRequested = historyDepthRequested;
    }

    public boolean isShallowHistory() {
        return shallowHistory;
    }

    public void setShallowHistory(boolean shallowHistory) {
        this.shallowHistory = shallowHistory;
    }

    public String getHistoryNote() {
        return historyNote;
    }

    public void setHistoryNote(String historyNote) {
        this.historyNote = historyNote;
    }

    public int getTotalFilesScanned() {
        return totalFilesScanned;
    }

    public void setTotalFilesScanned(int totalFilesScanned) {
        this.totalFilesScanned = totalFilesScanned;
    }

    public int getSupportedFilesParsed() {
        return supportedFilesParsed;
    }

    public void setSupportedFilesParsed(int supportedFilesParsed) {
        this.supportedFilesParsed = supportedFilesParsed;
    }

    public int getUnsupportedFilesCount() {
        return unsupportedFilesCount;
    }

    public void setUnsupportedFilesCount(int unsupportedFilesCount) {
        this.unsupportedFilesCount = unsupportedFilesCount;
    }

    public int getSkippedFilesCount() {
        return skippedFilesCount;
    }

    public void setSkippedFilesCount(int skippedFilesCount) {
        this.skippedFilesCount = skippedFilesCount;
    }

    public int getSyntaxErrorFilesCount() {
        return syntaxErrorFilesCount;
    }

    public void setSyntaxErrorFilesCount(int syntaxErrorFilesCount) {
        this.syntaxErrorFilesCount = syntaxErrorFilesCount;
    }

    public int getTotalLinesOfCode() {
        return totalLinesOfCode;
    }

    public void setTotalLinesOfCode(int totalLinesOfCode) {
        this.totalLinesOfCode = totalLinesOfCode;
    }

    public int getTotalCommentLines() {
        return totalCommentLines;
    }

    public void setTotalCommentLines(int totalCommentLines) {
        this.totalCommentLines = totalCommentLines;
    }

    public int getTotalClasses() {
        return totalClasses;
    }

    public void setTotalClasses(int totalClasses) {
        this.totalClasses = totalClasses;
    }

    public int getTotalFunctions() {
        return totalFunctions;
    }

    public void setTotalFunctions(int totalFunctions) {
        this.totalFunctions = totalFunctions;
    }

    public int getTotalImports() {
        return totalImports;
    }

    public void setTotalImports(int totalImports) {
        this.totalImports = totalImports;
    }

    public int getTotalExports() {
        return totalExports;
    }

    public void setTotalExports(int totalExports) {
        this.totalExports = totalExports;
    }

    public int getTotalCommitsAnalysed() {
        return totalCommitsAnalysed;
    }

    public void setTotalCommitsAnalysed(int totalCommitsAnalysed) {
        this.totalCommitsAnalysed = totalCommitsAnalysed;
    }

    public int getUniqueContributorsCount() {
        return uniqueContributorsCount;
    }

    public void setUniqueContributorsCount(int uniqueContributorsCount) {
        this.uniqueContributorsCount = uniqueContributorsCount;
    }

    public int getTotalCoChangePairs() {
        return totalCoChangePairs;
    }

    public void setTotalCoChangePairs(int totalCoChangePairs) {
        this.totalCoChangePairs = totalCoChangePairs;
    }

    public String getLanguageDistributionJson() {
        return languageDistributionJson;
    }

    public void setLanguageDistributionJson(String languageDistributionJson) {
        this.languageDistributionJson = languageDistributionJson;
    }

    public String getUnsupportedLanguagesJson() {
        return unsupportedLanguagesJson;
    }

    public void setUnsupportedLanguagesJson(String unsupportedLanguagesJson) {
        this.unsupportedLanguagesJson = unsupportedLanguagesJson;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(Instant startedAt) {
        this.startedAt = startedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(Instant completedAt) {
        this.completedAt = completedAt;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public String getDependencyStatus() {
        return dependencyStatus;
    }

    public void setDependencyStatus(String dependencyStatus) {
        this.dependencyStatus = dependencyStatus;
    }

    public String getArchitectureStatus() {
        return architectureStatus;
    }

    public void setArchitectureStatus(String architectureStatus) {
        this.architectureStatus = architectureStatus;
    }

    public int getTotalInternalDependencies() {
        return totalInternalDependencies;
    }

    public void setTotalInternalDependencies(int totalInternalDependencies) {
        this.totalInternalDependencies = totalInternalDependencies;
    }

    public int getTotalExternalDependencies() {
        return totalExternalDependencies;
    }

    public void setTotalExternalDependencies(int totalExternalDependencies) {
        this.totalExternalDependencies = totalExternalDependencies;
    }

    public int getTotalUnresolvedDependencies() {
        return totalUnresolvedDependencies;
    }

    public void setTotalUnresolvedDependencies(int totalUnresolvedDependencies) {
        this.totalUnresolvedDependencies = totalUnresolvedDependencies;
    }

    public int getTotalFunctionCalls() {
        return totalFunctionCalls;
    }

    public void setTotalFunctionCalls(int totalFunctionCalls) {
        this.totalFunctionCalls = totalFunctionCalls;
    }

    public int getTotalUnresolvedCalls() {
        return totalUnresolvedCalls;
    }

    public void setTotalUnresolvedCalls(int totalUnresolvedCalls) {
        this.totalUnresolvedCalls = totalUnresolvedCalls;
    }

    public int getTotalComponents() {
        return totalComponents;
    }

    public void setTotalComponents(int totalComponents) {
        this.totalComponents = totalComponents;
    }

    public int getCircularDependencyCount() {
        return circularDependencyCount;
    }

    public void setCircularDependencyCount(int circularDependencyCount) {
        this.circularDependencyCount = circularDependencyCount;
    }
}
