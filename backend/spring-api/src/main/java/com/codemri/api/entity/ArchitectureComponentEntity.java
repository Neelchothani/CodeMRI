package com.codemri.api.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "architecture_components")
public class ArchitectureComponentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "repository_id", nullable = false)
    private UUID repositoryId;

    @Column(name = "analysis_run_id", nullable = false)
    private UUID analysisRunId;

    @Column(name = "component_name", nullable = false, length = 256)
    private String componentName;

    @Column(name = "component_type", nullable = false, length = 64)
    private String componentType;

    @Column(name = "confidence", nullable = false)
    private double confidence;

    @Column(name = "evidence_json", columnDefinition = "TEXT")
    private String evidenceJson;

    @Column(name = "modules_json", columnDefinition = "TEXT")
    private String modulesJson;

    @Column(name = "file_count", nullable = false)
    private int fileCount;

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

    @Column(name = "coupling_between_components", nullable = false)
    private int couplingBetweenComponents;

    @Column(name = "structural_centrality", nullable = false)
    private double structuralCentrality;

    @Column(name = "is_circular", nullable = false)
    private boolean circular;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getRepositoryId() { return repositoryId; }
    public void setRepositoryId(UUID repositoryId) { this.repositoryId = repositoryId; }
    public UUID getAnalysisRunId() { return analysisRunId; }
    public void setAnalysisRunId(UUID analysisRunId) { this.analysisRunId = analysisRunId; }
    public String getComponentName() { return componentName; }
    public void setComponentName(String componentName) { this.componentName = componentName; }
    public String getComponentType() { return componentType; }
    public void setComponentType(String componentType) { this.componentType = componentType; }
    public double getConfidence() { return confidence; }
    public void setConfidence(double confidence) { this.confidence = confidence; }
    public String getEvidenceJson() { return evidenceJson; }
    public void setEvidenceJson(String evidenceJson) { this.evidenceJson = evidenceJson; }
    public String getModulesJson() { return modulesJson; }
    public void setModulesJson(String modulesJson) { this.modulesJson = modulesJson; }
    public int getFileCount() { return fileCount; }
    public void setFileCount(int fileCount) { this.fileCount = fileCount; }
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
    public int getCouplingBetweenComponents() { return couplingBetweenComponents; }
    public void setCouplingBetweenComponents(int couplingBetweenComponents) { this.couplingBetweenComponents = couplingBetweenComponents; }
    public double getStructuralCentrality() { return structuralCentrality; }
    public void setStructuralCentrality(double structuralCentrality) { this.structuralCentrality = structuralCentrality; }
    public boolean isCircular() { return circular; }
    public void setCircular(boolean circular) { this.circular = circular; }
}
