package com.codemri.api.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "dependency_metrics")
public class DependencyMetricEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "repository_id", nullable = false)
    private UUID repositoryId;

    @Column(name = "analysis_run_id", nullable = false)
    private UUID analysisRunId;

    @Column(name = "source_file_id", nullable = false)
    private UUID sourceFileId;

    @Column(name = "file_path", nullable = false, length = 1024)
    private String filePath;

    @Column(name = "language", nullable = false, length = 64)
    private String language;

    @Column(name = "in_degree", nullable = false)
    private int inDegree;

    @Column(name = "out_degree", nullable = false)
    private int outDegree;

    @Column(name = "fan_in", nullable = false)
    private int fanIn;

    @Column(name = "fan_out", nullable = false)
    private int fanOut;

    @Column(name = "internal_dependency_count", nullable = false)
    private int internalDependencyCount;

    @Column(name = "external_dependency_count", nullable = false)
    private int externalDependencyCount;

    @Column(name = "unresolved_dependency_count", nullable = false)
    private int unresolvedDependencyCount;

    @Column(name = "dependency_depth", nullable = false)
    private int dependencyDepth;

    @Column(name = "dependency_concentration", nullable = false)
    private double dependencyConcentration;

    @Column(name = "structural_centrality", nullable = false)
    private double structuralCentrality;

    @Column(name = "scc_id", nullable = false)
    private int sccId;

    @Column(name = "is_circular", nullable = false)
    private boolean circular;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getRepositoryId() { return repositoryId; }
    public void setRepositoryId(UUID repositoryId) { this.repositoryId = repositoryId; }
    public UUID getAnalysisRunId() { return analysisRunId; }
    public void setAnalysisRunId(UUID analysisRunId) { this.analysisRunId = analysisRunId; }
    public UUID getSourceFileId() { return sourceFileId; }
    public void setSourceFileId(UUID sourceFileId) { this.sourceFileId = sourceFileId; }
    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }
    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }
    public int getInDegree() { return inDegree; }
    public void setInDegree(int inDegree) { this.inDegree = inDegree; }
    public int getOutDegree() { return outDegree; }
    public void setOutDegree(int outDegree) { this.outDegree = outDegree; }
    public int getFanIn() { return fanIn; }
    public void setFanIn(int fanIn) { this.fanIn = fanIn; }
    public int getFanOut() { return fanOut; }
    public void setFanOut(int fanOut) { this.fanOut = fanOut; }
    public int getInternalDependencyCount() { return internalDependencyCount; }
    public void setInternalDependencyCount(int internalDependencyCount) { this.internalDependencyCount = internalDependencyCount; }
    public int getExternalDependencyCount() { return externalDependencyCount; }
    public void setExternalDependencyCount(int externalDependencyCount) { this.externalDependencyCount = externalDependencyCount; }
    public int getUnresolvedDependencyCount() { return unresolvedDependencyCount; }
    public void setUnresolvedDependencyCount(int unresolvedDependencyCount) { this.unresolvedDependencyCount = unresolvedDependencyCount; }
    public int getDependencyDepth() { return dependencyDepth; }
    public void setDependencyDepth(int dependencyDepth) { this.dependencyDepth = dependencyDepth; }
    public double getDependencyConcentration() { return dependencyConcentration; }
    public void setDependencyConcentration(double dependencyConcentration) { this.dependencyConcentration = dependencyConcentration; }
    public double getStructuralCentrality() { return structuralCentrality; }
    public void setStructuralCentrality(double structuralCentrality) { this.structuralCentrality = structuralCentrality; }
    public int getSccId() { return sccId; }
    public void setSccId(int sccId) { this.sccId = sccId; }
    public boolean isCircular() { return circular; }
    public void setCircular(boolean circular) { this.circular = circular; }
}
