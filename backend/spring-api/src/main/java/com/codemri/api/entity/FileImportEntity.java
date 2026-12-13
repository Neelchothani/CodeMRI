package com.codemri.api.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "file_imports")
public class FileImportEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "repository_id", nullable = false)
    private UUID repositoryId;

    @Column(name = "analysis_run_id", nullable = false)
    private UUID analysisRunId;

    @Column(name = "source_file_id", nullable = false)
    private UUID sourceFileId;

    @Column(name = "source_module", nullable = false, length = 512)
    private String sourceModule;

    @Column(name = "imported_symbols", columnDefinition = "TEXT")
    private String importedSymbols;

    @Column(name = "import_kind", nullable = false, length = 32)
    private String importKind;

    @Column(name = "raw_statement", columnDefinition = "TEXT")
    private String rawStatement;

    @Column(name = "line_number", nullable = false)
    private int lineNumber;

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

    public UUID getAnalysisRunId() {
        return analysisRunId;
    }

    public void setAnalysisRunId(UUID analysisRunId) {
        this.analysisRunId = analysisRunId;
    }

    public UUID getSourceFileId() {
        return sourceFileId;
    }

    public void setSourceFileId(UUID sourceFileId) {
        this.sourceFileId = sourceFileId;
    }

    public String getSourceModule() {
        return sourceModule;
    }

    public void setSourceModule(String sourceModule) {
        this.sourceModule = sourceModule;
    }

    public String getImportedSymbols() {
        return importedSymbols;
    }

    public void setImportedSymbols(String importedSymbols) {
        this.importedSymbols = importedSymbols;
    }

    public String getImportKind() {
        return importKind;
    }

    public void setImportKind(String importKind) {
        this.importKind = importKind;
    }

    public String getRawStatement() {
        return rawStatement;
    }

    public void setRawStatement(String rawStatement) {
        this.rawStatement = rawStatement;
    }

    public int getLineNumber() {
        return lineNumber;
    }

    public void setLineNumber(int lineNumber) {
        this.lineNumber = lineNumber;
    }
}
