package com.codemri.api.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "function_call_edges")
public class FunctionCallEdgeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "repository_id", nullable = false)
    private UUID repositoryId;

    @Column(name = "analysis_run_id", nullable = false)
    private UUID analysisRunId;

    @Column(name = "caller_file_id", nullable = false)
    private UUID callerFileId;

    @Column(name = "caller_file_path", nullable = false, length = 1024)
    private String callerFilePath;

    @Column(name = "caller_function", nullable = false, length = 512)
    private String callerFunction;

    @Column(name = "callee_file_id")
    private UUID calleeFileId;

    @Column(name = "callee_file_path", length = 1024)
    private String calleeFilePath;

    @Column(name = "callee_function", nullable = false, length = 512)
    private String calleeFunction;

    @Column(name = "call_type", nullable = false, length = 32)
    private String callType;

    @Column(name = "resolution_status", nullable = false, length = 32)
    private String resolutionStatus;

    @Column(name = "confidence", nullable = false)
    private double confidence;

    @Column(name = "evidence", columnDefinition = "TEXT")
    private String evidence;

    @Column(name = "line_number", nullable = false)
    private int lineNumber;

    @Column(name = "call_count", nullable = false)
    private int callCount = 1;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getRepositoryId() { return repositoryId; }
    public void setRepositoryId(UUID repositoryId) { this.repositoryId = repositoryId; }
    public UUID getAnalysisRunId() { return analysisRunId; }
    public void setAnalysisRunId(UUID analysisRunId) { this.analysisRunId = analysisRunId; }
    public UUID getCallerFileId() { return callerFileId; }
    public void setCallerFileId(UUID callerFileId) { this.callerFileId = callerFileId; }
    public String getCallerFilePath() { return callerFilePath; }
    public void setCallerFilePath(String callerFilePath) { this.callerFilePath = callerFilePath; }
    public String getCallerFunction() { return callerFunction; }
    public void setCallerFunction(String callerFunction) { this.callerFunction = callerFunction; }
    public UUID getCalleeFileId() { return calleeFileId; }
    public void setCalleeFileId(UUID calleeFileId) { this.calleeFileId = calleeFileId; }
    public String getCalleeFilePath() { return calleeFilePath; }
    public void setCalleeFilePath(String calleeFilePath) { this.calleeFilePath = calleeFilePath; }
    public String getCalleeFunction() { return calleeFunction; }
    public void setCalleeFunction(String calleeFunction) { this.calleeFunction = calleeFunction; }
    public String getCallType() { return callType; }
    public void setCallType(String callType) { this.callType = callType; }
    public String getResolutionStatus() { return resolutionStatus; }
    public void setResolutionStatus(String resolutionStatus) { this.resolutionStatus = resolutionStatus; }
    public double getConfidence() { return confidence; }
    public void setConfidence(double confidence) { this.confidence = confidence; }
    public String getEvidence() { return evidence; }
    public void setEvidence(String evidence) { this.evidence = evidence; }
    public int getLineNumber() { return lineNumber; }
    public void setLineNumber(int lineNumber) { this.lineNumber = lineNumber; }
    public int getCallCount() { return callCount; }
    public void setCallCount(int callCount) { this.callCount = callCount; }
}
