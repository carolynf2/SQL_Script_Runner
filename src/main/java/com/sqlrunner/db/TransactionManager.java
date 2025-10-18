package com.sqlrunner.db;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Manages database transactions for script execution.
 * Handles commit and rollback operations with proper error handling.
 */
public class TransactionManager {

    private static final Logger logger = LoggerFactory.getLogger(TransactionManager.class);

    /**
     * Begins a new transaction (no-op since auto-commit is already disabled).
     *
     * @param connection the database connection
     * @throws SQLException if a database access error occurs
     */
    public void beginTransaction(Connection connection) throws SQLException {
        if (connection == null) {
            throw new IllegalArgumentException("Connection cannot be null");
        }

        if (connection.getAutoCommit()) {
            logger.warn("Auto-commit is enabled, disabling it for transaction control");
            connection.setAutoCommit(false);
        }

        logger.debug("Transaction started");
    }

    /**
     * Commits the current transaction.
     *
     * @param connection the database connection
     * @throws SQLException if a database access error occurs
     */
    public void commitTransaction(Connection connection) throws SQLException {
        if (connection == null) {
            throw new IllegalArgumentException("Connection cannot be null");
        }

        try {
            connection.commit();
            logger.debug("Transaction committed successfully");
        } catch (SQLException e) {
            logger.error("Failed to commit transaction: {}", e.getMessage());
            throw e;
        }
    }

    /**
     * Rolls back the current transaction.
     *
     * @param connection the database connection
     */
    public void rollbackTransaction(Connection connection) {
        if (connection == null) {
            logger.warn("Cannot rollback: connection is null");
            return;
        }

        try {
            connection.rollback();
            logger.debug("Transaction rolled back successfully");
        } catch (SQLException e) {
            logger.error("Failed to rollback transaction: {}", e.getMessage(), e);
            // Don't throw exception during rollback - log and continue
        }
    }

    /**
     * Executes a database operation within a transaction.
     * Automatically commits on success or rolls back on failure.
     *
     * @param connection the database connection
     * @param operation the operation to execute
     * @param <T> the return type of the operation
     * @return the result of the operation
     * @throws SQLException if the operation fails
     */
    public <T> T executeInTransaction(Connection connection, TransactionalOperation<T> operation)
            throws SQLException {

        beginTransaction(connection);

        try {
            T result = operation.execute(connection);
            commitTransaction(connection);
            return result;
        } catch (SQLException e) {
            logger.warn("Transaction failed, rolling back: {}", e.getMessage());
            rollbackTransaction(connection);
            throw e;
        }
    }

    /**
     * Functional interface for transactional operations.
     *
     * @param <T> the return type
     */
    @FunctionalInterface
    public interface TransactionalOperation<T> {
        T execute(Connection connection) throws SQLException;
    }
}
