package com.sqlrunner.model;

/**
 * Represents the execution status of a SQL script.
 */
public enum ExecutionStatus {
    /**
     * Script executed successfully and transaction was committed.
     */
    SUCCESS,

    /**
     * Script execution failed and transaction was rolled back.
     */
    FAILED,

    /**
     * Script was skipped due to a previous failure (stop on first error).
     */
    SKIPPED,

    /**
     * Script execution is currently in progress.
     */
    IN_PROGRESS,

    /**
     * Script has not been executed yet.
     */
    PENDING
}
