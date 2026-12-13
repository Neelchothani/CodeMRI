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
@Table(name = "contributors")
public class ContributorEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "repository_id", nullable = false)
    private UUID repositoryId;

    @Column(name = "analysis_run_id", nullable = false)
    private UUID analysisRunId;

    @Column(name = "name", nullable = false, length = 256)
    private String name;

    @Column(name = "email", nullable = false, length = 256)
    private String email;

    @Column(name = "commit_count", nullable = false)
    private int commitCount;

    @Column(name = "total_insertions", nullable = false)
    private int totalInsertions;

    @Column(name = "total_deletions", nullable = false)
    private int totalDeletions;

    @Column(name = "first_commit_at")
    private Instant firstCommitAt;

    @Column(name = "last_commit_at")
    private Instant lastCommitAt;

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

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public int getCommitCount() {
        return commitCount;
    }

    public void setCommitCount(int commitCount) {
        this.commitCount = commitCount;
    }

    public int getTotalInsertions() {
        return totalInsertions;
    }

    public void setTotalInsertions(int totalInsertions) {
        this.totalInsertions = totalInsertions;
    }

    public int getTotalDeletions() {
        return totalDeletions;
    }

    public void setTotalDeletions(int totalDeletions) {
        this.totalDeletions = totalDeletions;
    }

    public Instant getFirstCommitAt() {
        return firstCommitAt;
    }

    public void setFirstCommitAt(Instant firstCommitAt) {
        this.firstCommitAt = firstCommitAt;
    }

    public Instant getLastCommitAt() {
        return lastCommitAt;
    }

    public void setLastCommitAt(Instant lastCommitAt) {
        this.lastCommitAt = lastCommitAt;
    }
}
