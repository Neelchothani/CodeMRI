package com.codemri.api.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "repositories")
public class RepositoryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "repository_url", nullable = false, unique = true, length = 512)
    private String repositoryUrl;

    @Column(name = "owner", nullable = false, length = 128)
    private String owner;

    @Column(name = "name", nullable = false, length = 128)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 64)
    private RepositoryStatus status;

    @Column(name = "analysis_engine_status", length = 64)
    private String analysisEngineStatus;

    @Column(name = "analysis_message", columnDefinition = "TEXT")
    private String analysisMessage;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "default_branch", length = 128)
    private String defaultBranch;

    @Column(name = "primary_language", length = 128)
    private String primaryLanguage;

    @Column(name = "stars_count")
    private Integer starsCount;

    @Column(name = "forks_count")
    private Integer forksCount;

    @Column(name = "open_issues_count")
    private Integer openIssuesCount;

    @Column(name = "repo_size_kb")
    private Long repoSizeKb;

    @Column(name = "repo_created_at")
    private Instant repoCreatedAt;

    @Column(name = "repo_updated_at")
    private Instant repoUpdatedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "ingestion_status", length = 64)
    private IngestionStatus ingestionStatus;

    @Column(name = "workspace_reference", length = 256)
    private String workspaceReference;

    @Column(name = "cloned_commit_sha", length = 64)
    private String clonedCommitSha;

    @Column(name = "ingested_file_count")
    private Integer ingestedFileCount;

    @Column(name = "ingestion_started_at")
    private Instant ingestionStartedAt;

    @Column(name = "ingestion_completed_at")
    private Instant ingestionCompletedAt;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        if (this.createdAt == null) {
            this.createdAt = now;
        }
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getRepositoryUrl() {
        return repositoryUrl;
    }

    public void setRepositoryUrl(String repositoryUrl) {
        this.repositoryUrl = repositoryUrl;
    }

    public String getOwner() {
        return owner;
    }

    public void setOwner(String owner) {
        this.owner = owner;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public RepositoryStatus getStatus() {
        return status;
    }

    public void setStatus(RepositoryStatus status) {
        this.status = status;
    }

    public String getAnalysisEngineStatus() {
        return analysisEngineStatus;
    }

    public void setAnalysisEngineStatus(String analysisEngineStatus) {
        this.analysisEngineStatus = analysisEngineStatus;
    }

    public String getAnalysisMessage() {
        return analysisMessage;
    }

    public void setAnalysisMessage(String analysisMessage) {
        this.analysisMessage = analysisMessage;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getDefaultBranch() {
        return defaultBranch;
    }

    public void setDefaultBranch(String defaultBranch) {
        this.defaultBranch = defaultBranch;
    }

    public String getPrimaryLanguage() {
        return primaryLanguage;
    }

    public void setPrimaryLanguage(String primaryLanguage) {
        this.primaryLanguage = primaryLanguage;
    }

    public Integer getStarsCount() {
        return starsCount;
    }

    public void setStarsCount(Integer starsCount) {
        this.starsCount = starsCount;
    }

    public Integer getForksCount() {
        return forksCount;
    }

    public void setForksCount(Integer forksCount) {
        this.forksCount = forksCount;
    }

    public Integer getOpenIssuesCount() {
        return openIssuesCount;
    }

    public void setOpenIssuesCount(Integer openIssuesCount) {
        this.openIssuesCount = openIssuesCount;
    }

    public Long getRepoSizeKb() {
        return repoSizeKb;
    }

    public void setRepoSizeKb(Long repoSizeKb) {
        this.repoSizeKb = repoSizeKb;
    }

    public Instant getRepoCreatedAt() {
        return repoCreatedAt;
    }

    public void setRepoCreatedAt(Instant repoCreatedAt) {
        this.repoCreatedAt = repoCreatedAt;
    }

    public Instant getRepoUpdatedAt() {
        return repoUpdatedAt;
    }

    public void setRepoUpdatedAt(Instant repoUpdatedAt) {
        this.repoUpdatedAt = repoUpdatedAt;
    }

    public IngestionStatus getIngestionStatus() {
        return ingestionStatus;
    }

    public void setIngestionStatus(IngestionStatus ingestionStatus) {
        this.ingestionStatus = ingestionStatus;
    }

    public String getWorkspaceReference() {
        return workspaceReference;
    }

    public void setWorkspaceReference(String workspaceReference) {
        this.workspaceReference = workspaceReference;
    }

    public String getClonedCommitSha() {
        return clonedCommitSha;
    }

    public void setClonedCommitSha(String clonedCommitSha) {
        this.clonedCommitSha = clonedCommitSha;
    }

    public Integer getIngestedFileCount() {
        return ingestedFileCount;
    }

    public void setIngestedFileCount(Integer ingestedFileCount) {
        this.ingestedFileCount = ingestedFileCount;
    }

    public Instant getIngestionStartedAt() {
        return ingestionStartedAt;
    }

    public void setIngestionStartedAt(Instant ingestionStartedAt) {
        this.ingestionStartedAt = ingestionStartedAt;
    }

    public Instant getIngestionCompletedAt() {
        return ingestionCompletedAt;
    }

    public void setIngestionCompletedAt(Instant ingestionCompletedAt) {
        this.ingestionCompletedAt = ingestionCompletedAt;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
