package com.codemri.api.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "dependency_edges")
public class DependencyEdgeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "repository_id", nullable = false)
    private UUID repositoryId;

    @Column(name = "analysis_run_id", nullable = false)
    private UUID analysisRunId;

    @Column(name = "source_file_id", nullable = false)
    private UUID sourceFileId;

    @Column(name = "source_file_path", nullable = false, length = 1024)
    private String sourceFilePath;

    @Column(name = "target_file_id")
    private UUID targetFileId;

    @Column(name = "target_identifier", nullable = false, length = 1024)
    private String targetIdentifier;

    @Column(name = "imported_symbol", nullable = false, length = 512)
    private String importedSymbol = "";

    @Column(name = "raw_statement", columnDefinition = "TEXT")
    private String rawStatement;

    @Column(name = "language", nullable = false, length = 64)
    private String language;

    @Column(name = "dependency_type", nullable = false, length = 32)
    private String dependencyType;

    @Column(name = "resolution_status", nullable = false, length = 32)
    private String resolutionStatus;

    @Column(name = "confidence", nullable = false)
    private double confidence;

    @Column(name = "evidence", columnDefinition = "TEXT")
    private String evidence;

    @Column(name = "line_number", nullable = false)
    private int lineNumber;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getRepositoryId() { return repositoryId; }
    public void setRepositoryId(UUID repositoryId) { this.repositoryId = repositoryId; }
    public UUID getAnalysisRunId() { return analysisRunId; }
    public void setAnalysisRunId(UUID analysisRunId) { this.analysisRunId = analysisRunId; }
    public UUID getSourceFileId() { return sourceFileId; }
    public void setSourceFileId(UUID sourceFileId) { this.sourceFileId = sourceFileId; }
    public String getSourceFilePath() { return sourceFilePath; }
    public void setSourceFilePath(String sourceFilePath) { this.sourceFilePath = sourceFilePath; }
    public UUID getTargetFileId() { return targetFileId; }
    public void setTargetFileId(UUID targetFileId) { this.targetFileId = targetFileId; }
    public String getTargetIdentifier() { return targetIdentifier; }
    public void setTargetIdentifier(String targetIdentifier) { this.targetIdentifier = targetIdentifier; }
    public String getImportedSymbol() { return importedSymbol; }
    public void setImportedSymbol(String importedSymbol) { this.importedSymbol = importedSymbol; }
    public String getRawStatement() { return rawStatement; }
    public void setRawStatement(String rawStatement) { this.rawStatement = rawStatement; }
    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }
    public String getDependencyType() { return dependencyType; }
    public void setDependencyType(String dependencyType) { this.dependencyType = dependencyType; }
    public String getResolutionStatus() { return resolutionStatus; }
    public void setResolutionStatus(String resolutionStatus) { this.resolutionStatus = resolutionStatus; }
    public double getConfidence() { return confidence; }
    public void setConfidence(double confidence) { this.confidence = confidence; }
    public String getEvidence() { return evidence; }
    public void setEvidence(String evidence) { this.evidence = evidence; }
    public int getLineNumber() { return lineNumber; }
    public void setLineNumber(int lineNumber) { this.lineNumber = lineNumber; }
}
