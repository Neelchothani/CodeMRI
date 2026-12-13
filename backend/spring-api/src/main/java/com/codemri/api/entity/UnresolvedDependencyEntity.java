package com.codemri.api.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "unresolved_dependencies")
public class UnresolvedDependencyEntity {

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

    @Column(name = "source_module", nullable = false, length = 512)
    private String sourceModule;

    @Column(name = "imported_symbol", nullable = false, length = 512)
    private String importedSymbol = "";

    @Column(name = "raw_statement", columnDefinition = "TEXT")
    private String rawStatement;

    @Column(name = "language", nullable = false, length = 64)
    private String language;

    @Column(name = "dependency_type", nullable = false, length = 32)
    private String dependencyType;

    @Column(name = "reason", columnDefinition = "TEXT")
    private String reason;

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
    public String getSourceModule() { return sourceModule; }
    public void setSourceModule(String sourceModule) { this.sourceModule = sourceModule; }
    public String getImportedSymbol() { return importedSymbol; }
    public void setImportedSymbol(String importedSymbol) { this.importedSymbol = importedSymbol; }
    public String getRawStatement() { return rawStatement; }
    public void setRawStatement(String rawStatement) { this.rawStatement = rawStatement; }
    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }
    public String getDependencyType() { return dependencyType; }
    public void setDependencyType(String dependencyType) { this.dependencyType = dependencyType; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public int getLineNumber() { return lineNumber; }
    public void setLineNumber(int lineNumber) { this.lineNumber = lineNumber; }
}
