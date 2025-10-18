package com.sqlrunner.core;

import com.sqlrunner.db.TransactionManager;
import com.sqlrunner.model.ExecutionResult;
import com.sqlrunner.model.ExecutionStatus;
import com.sqlrunner.model.Script;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Executes individual SQL scripts with transaction management.
 * Handles error capturing and detailed logging of execution results.
 */
public class ScriptExecutor {

    private static final Logger logger = LoggerFactory.getLogger(ScriptExecutor.class);
    private final TransactionManager transactionManager;
    private final int queryTimeout;

    public ScriptExecutor(int queryTimeout) {
        this.transactionManager = new TransactionManager();
        this.queryTimeout = queryTimeout;
    }

    public ScriptExecutor() {
        this(300); // Default 5 minutes
    }

    /**
     * Executes a SQL script within a transaction.
     *
     * @param script the script to execute
     * @param connection the database connection
     * @return ExecutionResult containing execution details
     */
    public ExecutionResult executeScript(Script script, Connection connection) {
        ExecutionResult result = new ExecutionResult(
                script.getFileName(),
                script.getAbsolutePath()
        );

        result.setStartTime(LocalDateTime.now());
        result.setStatus(ExecutionStatus.IN_PROGRESS);

        logger.info("Executing script [{}]: {}", script.executionOrder(), script.getFileName());

        try {
            // Begin transaction
            transactionManager.beginTransaction(connection);

            // Parse and execute SQL statements
            List<String> statements = parseStatements(script.content());
            int totalRowsAffected = 0;

            for (String sql : statements) {
                if (sql.isBlank()) {
                    continue;
                }

                result.addStatement(sql);
                logger.debug("Executing SQL: {}", sql.substring(0, Math.min(sql.length(), 100)));

                try (Statement stmt = connection.createStatement()) {
                    stmt.setQueryTimeout(queryTimeout);

                    boolean hasResultSet = stmt.execute(sql);

                    if (!hasResultSet) {
                        int rowsAffected = stmt.getUpdateCount();
                        if (rowsAffected >= 0) {
                            totalRowsAffected += rowsAffected;
                            logger.debug("Rows affected: {}", rowsAffected);
                        }
                    } else {
                        // Query returned a result set (SELECT, etc.)
                        try (ResultSet rs = stmt.getResultSet()) {
                            // Just consume the result set
                            int rowCount = 0;
                            while (rs.next()) {
                                rowCount++;
                            }
                            logger.debug("Query returned {} rows", rowCount);
                        }
                    }
                }
            }

            result.setRowsAffected(totalRowsAffected);

            // Commit transaction
            transactionManager.commitTransaction(connection);
            result.setTransactionCommitted(true);
            result.setStatus(ExecutionStatus.SUCCESS);

            logger.info("Script [{}] executed successfully. Rows affected: {}",
                    script.executionOrder(), totalRowsAffected);

        } catch (SQLException e) {
            // Rollback transaction
            transactionManager.rollbackTransaction(connection);
            result.setTransactionCommitted(false);
            result.setStatus(ExecutionStatus.FAILED);

            // Capture error details
            result.setErrorMessage(e.getMessage());
            result.setSqlState(e.getSQLState());
            result.setErrorCode(e.getErrorCode());
            result.setStackTrace(getStackTrace(e));

            logger.error("Script [{}] failed: {} (SQL State: {}, Error Code: {})",
                    script.executionOrder(), e.getMessage(), e.getSQLState(), e.getErrorCode());
            logger.debug("Stack trace:", e);

        } catch (Exception e) {
            // Unexpected error
            transactionManager.rollbackTransaction(connection);
            result.setTransactionCommitted(false);
            result.setStatus(ExecutionStatus.FAILED);
            result.setErrorMessage(e.getMessage());
            result.setStackTrace(getStackTrace(e));

            logger.error("Unexpected error executing script [{}]: {}",
                    script.executionOrder(), e.getMessage(), e);

        } finally {
            result.setEndTime(LocalDateTime.now());
        }

        return result;
    }

    /**
     * Parses SQL script content into individual statements.
     * Handles GO batch separator (SQL Server) and semicolon separators.
     */
    private List<String> parseStatements(String scriptContent) {
        List<String> statements = new ArrayList<>();

        // Split by GO (SQL Server batch separator) - case insensitive
        String[] batches = scriptContent.split("(?i)^\\s*GO\\s*$", -1);

        for (String batch : batches) {
            String trimmed = batch.trim();
            if (!trimmed.isEmpty()) {
                // Check if batch contains multiple statements separated by semicolon
                if (trimmed.contains(";")) {
                    // Split by semicolon but be careful with string literals
                    String[] stmts = trimmed.split(";");
                    for (String stmt : stmts) {
                        String trimmedStmt = stmt.trim();
                        if (!trimmedStmt.isEmpty()) {
                            statements.add(trimmedStmt);
                        }
                    }
                } else {
                    statements.add(trimmed);
                }
            }
        }

        logger.debug("Parsed {} SQL statement(s) from script", statements.size());
        return statements;
    }

    /**
     * Converts exception stack trace to string.
     */
    private String getStackTrace(Throwable throwable) {
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        throwable.printStackTrace(pw);
        return sw.toString();
    }
}
