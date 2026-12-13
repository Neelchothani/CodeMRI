package com.codemri.api.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "unresolved_function_calls")
public class UnresolvedFunctionCallEntity {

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

    @Column(name = "callee_expression", nullable = false, length = 512)
    private String calleeExpression;

    @Column(name = "call_type", nullable = false, length = 32)
    private String callType;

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
    public UUID getCallerFileId() { return callerFileId; }
    public void setCallerFileId(UUID callerFileId) { this.callerFileId = callerFileId; }
    public String getCallerFilePath() { return callerFilePath; }
    public void setCallerFilePath(String callerFilePath) { this.callerFilePath = callerFilePath; }
    public String getCallerFunction() { return callerFunction; }
    public void setCallerFunction(String callerFunction) { this.callerFunction = callerFunction; }
    public String getCalleeExpression() { return calleeExpression; }
    public void setCalleeExpression(String calleeExpression) { this.calleeExpression = calleeExpression; }
    public String getCallType() { return callType; }
    public void setCallType(String callType) { this.callType = callType; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public int getLineNumber() { return lineNumber; }
    public void setLineNumber(int lineNumber) { this.lineNumber = lineNumber; }
}
