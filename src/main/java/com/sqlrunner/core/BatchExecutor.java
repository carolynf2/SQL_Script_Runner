package com.sqlrunner.core;

import com.sqlrunner.db.ConnectionFactory;
import com.sqlrunner.model.BatchResult;
import com.sqlrunner.model.ExecutionResult;
import com.sqlrunner.model.ExecutionStatus;
import com.sqlrunner.model.Script;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Orchestrates the execution of multiple SQL scripts.
 * Implements "stop on first error" behavior and manages the overall batch execution.
 */
public class BatchExecutor {

    private static final Logger logger = LoggerFactory.getLogger(BatchExecutor.class);
    private final ConnectionFactory connectionFactory;
    private final ScriptExecutor scriptExecutor;
    private final boolean stopOnFirstError;

    public BatchExecutor(ConnectionFactory connectionFactory, int queryTimeout, boolean stopOnFirstError) {
        this.connectionFactory = connectionFactory;
        this.scriptExecutor = new ScriptExecutor(queryTimeout);
        this.stopOnFirstError = stopOnFirstError;
    }

    public BatchExecutor(ConnectionFactory connectionFactory) {
        this(connectionFactory, 300, true); // Default: 5 min timeout, stop on first error
    }

    /**
     * Executes a batch of SQL scripts.
     *
     * @param scripts the list of scripts to execute in order
     * @param scriptDirectory the directory containing the scripts
     * @return BatchResult containing overall execution summary and individual results
     */
    public BatchResult executeBatch(List<Script> scripts, String scriptDirectory) {
        BatchResult batchResult = new BatchResult(
                connectionFactory.getConfig().getMaskedConnectionString(),
                scriptDirectory
        );

        logger.info("=".repeat(80));
        logger.info("Starting batch execution of {} script(s)", scripts.size());
        logger.info("Database: {}", connectionFactory.getConfig().getMaskedConnectionString());
        logger.info("Directory: {}", scriptDirectory);
        logger.info("Stop on first error: {}", stopOnFirstError);
        logger.info("=".repeat(80));

        if (scripts.isEmpty()) {
            logger.warn("No scripts to execute");
            batchResult.finalizeBatch();
            return batchResult;
        }

        Connection connection = null;
        boolean errorOccurred = false;

        try {
            // Create database connection
            connection = connectionFactory.createConnection();
            logger.info("Database connection established");

            // Execute each script
            for (Script script : scripts) {
                ExecutionResult result;

                if (errorOccurred && stopOnFirstError) {
                    // Skip remaining scripts after first error
                    result = createSkippedResult(script);
                    logger.info("Skipping script [{}]: {} (previous error occurred)",
                            script.executionOrder(), script.getFileName());
                } else {
                    // Execute the script
                    result = scriptExecutor.executeScript(script, connection);

                    // Check if execution failed
                    if (result.getStatus() == ExecutionStatus.FAILED) {
                        errorOccurred = true;
                        logger.error("Script [{}] failed: {}",
                                script.executionOrder(), result.getErrorMessage());
                    }
                }

                batchResult.addExecutionResult(result);
            }

        } catch (SQLException e) {
            logger.error("Database connection error: {}", e.getMessage(), e);
            // Mark any pending scripts as failed
            markRemainingScriptsAsFailed(scripts, batchResult, e);

        } finally {
            // Close connection
            if (connection != null) {
                try {
                    connection.close();
                    logger.info("Database connection closed");
                } catch (SQLException e) {
                    logger.error("Error closing connection: {}", e.getMessage(), e);
                }
            }
        }

        // Finalize batch and calculate summary
        batchResult.finalizeBatch();

        logger.info("=".repeat(80));
        logger.info("Batch execution completed");
        logger.info("Total: {} | Success: {} | Failed: {} | Skipped: {}",
                batchResult.getTotalScripts(),
                batchResult.getSuccessfulScripts(),
                batchResult.getFailedScripts(),
                batchResult.getSkippedScripts());
        logger.info("Overall Status: {}", batchResult.getOverallStatus());
        logger.info("Total Duration: {}ms ({} seconds)",
                batchResult.getTotalDurationMs(),
                batchResult.getTotalDurationMs() / 1000.0);
        logger.info("=".repeat(80));

        return batchResult;
    }

    /**
     * Creates an ExecutionResult for a skipped script.
     */
    private ExecutionResult createSkippedResult(Script script) {
        ExecutionResult result = new ExecutionResult(
                script.getFileName(),
                script.getAbsolutePath()
        );
        result.setStatus(ExecutionStatus.SKIPPED);
        result.setStartTime(LocalDateTime.now());
        result.setEndTime(LocalDateTime.now());
        result.setErrorMessage("Skipped due to previous script failure (stop on first error)");
        return result;
    }

    /**
     * Marks all scripts that haven't been executed as failed due to connection error.
     */
    private void markRemainingScriptsAsFailed(List<Script> scripts, BatchResult batchResult, SQLException e) {
        int executedCount = batchResult.getExecutionResults().size();

        for (int i = executedCount; i < scripts.size(); i++) {
            Script script = scripts.get(i);
            ExecutionResult result = new ExecutionResult(
                    script.getFileName(),
                    script.getAbsolutePath()
            );
            result.setStatus(ExecutionStatus.FAILED);
            result.setStartTime(LocalDateTime.now());
            result.setEndTime(LocalDateTime.now());
            result.setErrorMessage("Not executed due to database connection error: " + e.getMessage());
            result.setSqlState(e.getSQLState());
            result.setErrorCode(e.getErrorCode());

            batchResult.addExecutionResult(result);
        }
    }

    /**
     * Tests the database connection before executing scripts.
     *
     * @return true if connection is successful, false otherwise
     */
    public boolean testConnection() {
        return connectionFactory.testConnection();
    }

    /**
     * Gets database information.
     *
     * @return database product name and version
     * @throws SQLException if connection fails
     */
    public String getDatabaseInfo() throws SQLException {
        return connectionFactory.getDatabaseInfo();
    }
}
