package com.sqlrunner.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.xml.bind.annotation.*;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Represents the result of executing a batch of SQL scripts.
 * Contains overall execution summary and individual script results.
 */
@XmlRootElement(name = "batchResult")
@XmlAccessorType(XmlAccessType.FIELD)
public class BatchResult {

    @JsonProperty("batchStartTime")
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS")
    @XmlElement
    private LocalDateTime batchStartTime;

    @JsonProperty("batchEndTime")
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS")
    @XmlElement
    private LocalDateTime batchEndTime;

    @JsonProperty("totalDurationMs")
    @XmlElement
    private long totalDurationMs;

    @JsonProperty("totalScripts")
    @XmlElement
    private int totalScripts;

    @JsonProperty("successfulScripts")
    @XmlElement
    private int successfulScripts;

    @JsonProperty("failedScripts")
    @XmlElement
    private int failedScripts;

    @JsonProperty("skippedScripts")
    @XmlElement
    private int skippedScripts;

    @JsonProperty("overallStatus")
    @XmlElement
    private String overallStatus;

    @JsonProperty("databaseUrl")
    @XmlElement
    private String databaseUrl;

    @JsonProperty("scriptDirectory")
    @XmlElement
    private String scriptDirectory;

    @JsonProperty("executionResults")
    @XmlElementWrapper(name = "executionResults")
    @XmlElement(name = "result")
    private List<ExecutionResult> executionResults;

    @JsonProperty("errorSummary")
    @XmlElement
    private String errorSummary;

    // Default constructor for JAXB and Jackson
    public BatchResult() {
        this.executionResults = new ArrayList<>();
    }

    public BatchResult(String databaseUrl, String scriptDirectory) {
        this.databaseUrl = databaseUrl;
        this.scriptDirectory = scriptDirectory;
        this.executionResults = new ArrayList<>();
        this.batchStartTime = LocalDateTime.now();
    }

    /**
     * Finalizes the batch execution by calculating summary statistics.
     */
    public void finalizeBatch() {
        this.batchEndTime = LocalDateTime.now();
        if (batchStartTime != null && batchEndTime != null) {
            this.totalDurationMs = Duration.between(batchStartTime, batchEndTime).toMillis();
        }

        this.totalScripts = executionResults.size();
        this.successfulScripts = (int) executionResults.stream()
                .filter(r -> r.getStatus() == ExecutionStatus.SUCCESS)
                .count();
        this.failedScripts = (int) executionResults.stream()
                .filter(r -> r.getStatus() == ExecutionStatus.FAILED)
                .count();
        this.skippedScripts = (int) executionResults.stream()
                .filter(r -> r.getStatus() == ExecutionStatus.SKIPPED)
                .count();

        // Determine overall status
        if (failedScripts > 0) {
            this.overallStatus = "FAILED";
            this.errorSummary = String.format("%d script(s) failed, %d skipped",
                    failedScripts, skippedScripts);
        } else if (totalScripts == successfulScripts) {
            this.overallStatus = "SUCCESS";
            this.errorSummary = null;
        } else {
            this.overallStatus = "PARTIAL";
            this.errorSummary = String.format("%d skipped", skippedScripts);
        }
    }

    public void addExecutionResult(ExecutionResult result) {
        if (this.executionResults == null) {
            this.executionResults = new ArrayList<>();
        }
        this.executionResults.add(result);
    }

    // Getters and Setters
    public LocalDateTime getBatchStartTime() {
        return batchStartTime;
    }

    public void setBatchStartTime(LocalDateTime batchStartTime) {
        this.batchStartTime = batchStartTime;
    }

    public LocalDateTime getBatchEndTime() {
        return batchEndTime;
    }

    public void setBatchEndTime(LocalDateTime batchEndTime) {
        this.batchEndTime = batchEndTime;
    }

    public long getTotalDurationMs() {
        return totalDurationMs;
    }

    public void setTotalDurationMs(long totalDurationMs) {
        this.totalDurationMs = totalDurationMs;
    }

    public int getTotalScripts() {
        return totalScripts;
    }

    public void setTotalScripts(int totalScripts) {
        this.totalScripts = totalScripts;
    }

    public int getSuccessfulScripts() {
        return successfulScripts;
    }

    public void setSuccessfulScripts(int successfulScripts) {
        this.successfulScripts = successfulScripts;
    }

    public int getFailedScripts() {
        return failedScripts;
    }

    public void setFailedScripts(int failedScripts) {
        this.failedScripts = failedScripts;
    }

    public int getSkippedScripts() {
        return skippedScripts;
    }

    public void setSkippedScripts(int skippedScripts) {
        this.skippedScripts = skippedScripts;
    }

    public String getOverallStatus() {
        return overallStatus;
    }

    public void setOverallStatus(String overallStatus) {
        this.overallStatus = overallStatus;
    }

    public String getDatabaseUrl() {
        return databaseUrl;
    }

    public void setDatabaseUrl(String databaseUrl) {
        this.databaseUrl = databaseUrl;
    }

    public String getScriptDirectory() {
        return scriptDirectory;
    }

    public void setScriptDirectory(String scriptDirectory) {
        this.scriptDirectory = scriptDirectory;
    }

    public List<ExecutionResult> getExecutionResults() {
        return executionResults;
    }

    public void setExecutionResults(List<ExecutionResult> executionResults) {
        this.executionResults = executionResults;
    }

    public String getErrorSummary() {
        return errorSummary;
    }

    public void setErrorSummary(String errorSummary) {
        this.errorSummary = errorSummary;
    }

    @Override
    public String toString() {
        return String.format("BatchResult[total=%d, success=%d, failed=%d, skipped=%d, status=%s]",
                totalScripts, successfulScripts, failedScripts, skippedScripts, overallStatus);
    }
}
