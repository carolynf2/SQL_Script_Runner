package com.sqlrunner.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.xml.bind.annotation.*;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Represents the result of executing a single SQL script.
 * Contains execution status, timing information, rows affected, and error details.
 */
@XmlRootElement(name = "executionResult")
@XmlAccessorType(XmlAccessType.FIELD)
public class ExecutionResult {

    @JsonProperty("scriptName")
    @XmlElement
    private String scriptName;

    @JsonProperty("scriptPath")
    @XmlElement
    private String scriptPath;

    @JsonProperty("status")
    @XmlElement
    private ExecutionStatus status;

    @JsonProperty("startTime")
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS")
    @XmlElement
    private LocalDateTime startTime;

    @JsonProperty("endTime")
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS")
    @XmlElement
    private LocalDateTime endTime;

    @JsonProperty("durationMs")
    @XmlElement
    private long durationMs;

    @JsonProperty("rowsAffected")
    @XmlElement
    private int rowsAffected;

    @JsonProperty("errorMessage")
    @XmlElement
    private String errorMessage;

    @JsonProperty("sqlState")
    @XmlElement
    private String sqlState;

    @JsonProperty("errorCode")
    @XmlElement
    private Integer errorCode;

    @JsonProperty("stackTrace")
    @XmlElement
    private String stackTrace;

    @JsonProperty("transactionCommitted")
    @XmlElement
    private boolean transactionCommitted;

    @JsonProperty("statements")
    @XmlElementWrapper(name = "statements")
    @XmlElement(name = "statement")
    private List<String> statements;

    // Default constructor for JAXB and Jackson
    public ExecutionResult() {
        this.statements = new ArrayList<>();
    }

    public ExecutionResult(String scriptName, String scriptPath) {
        this.scriptName = scriptName;
        this.scriptPath = scriptPath;
        this.status = ExecutionStatus.PENDING;
        this.statements = new ArrayList<>();
    }

    // Getters and Setters
    public String getScriptName() {
        return scriptName;
    }

    public void setScriptName(String scriptName) {
        this.scriptName = scriptName;
    }

    public String getScriptPath() {
        return scriptPath;
    }

    public void setScriptPath(String scriptPath) {
        this.scriptPath = scriptPath;
    }

    public ExecutionStatus getStatus() {
        return status;
    }

    public void setStatus(ExecutionStatus status) {
        this.status = status;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
        if (startTime != null && endTime != null) {
            this.durationMs = Duration.between(startTime, endTime).toMillis();
        }
    }

    public long getDurationMs() {
        return durationMs;
    }

    public void setDurationMs(long durationMs) {
        this.durationMs = durationMs;
    }

    public int getRowsAffected() {
        return rowsAffected;
    }

    public void setRowsAffected(int rowsAffected) {
        this.rowsAffected = rowsAffected;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public String getSqlState() {
        return sqlState;
    }

    public void setSqlState(String sqlState) {
        this.sqlState = sqlState;
    }

    public Integer getErrorCode() {
        return errorCode;
    }

    public void setErrorCode(Integer errorCode) {
        this.errorCode = errorCode;
    }

    public String getStackTrace() {
        return stackTrace;
    }

    public void setStackTrace(String stackTrace) {
        this.stackTrace = stackTrace;
    }

    public boolean isTransactionCommitted() {
        return transactionCommitted;
    }

    public void setTransactionCommitted(boolean transactionCommitted) {
        this.transactionCommitted = transactionCommitted;
    }

    public List<String> getStatements() {
        return statements;
    }

    public void setStatements(List<String> statements) {
        this.statements = statements;
    }

    public void addStatement(String statement) {
        if (this.statements == null) {
            this.statements = new ArrayList<>();
        }
        this.statements.add(statement);
    }

    @Override
    public String toString() {
        return String.format("ExecutionResult[script=%s, status=%s, duration=%dms, rows=%d]",
                scriptName, status, durationMs, rowsAffected);
    }
}
