package com.sqlrunner.db;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Factory for creating database connections to SQL Server.
 */
public class ConnectionFactory {

    private static final Logger logger = LoggerFactory.getLogger(ConnectionFactory.class);
    private final DatabaseConfig config;

    public ConnectionFactory(DatabaseConfig config) {
        this.config = config;
        loadDriverClass();
    }

    /**
     * Loads the SQL Server JDBC driver class.
     */
    private void loadDriverClass() {
        try {
            Class.forName("com.microsoft.sqlserver.jdbc.SQLServerDriver");
            logger.debug("SQL Server JDBC driver loaded successfully");
        } catch (ClassNotFoundException e) {
            logger.error("Failed to load SQL Server JDBC driver", e);
            throw new RuntimeException("SQL Server JDBC driver not found in classpath", e);
        }
    }

    /**
     * Creates a new database connection.
     *
     * @return a new Connection object
     * @throws SQLException if a database access error occurs
     */
    public Connection createConnection() throws SQLException {
        logger.debug("Creating database connection: {}", config.getMaskedConnectionString());

        Properties props = new Properties();

        // Add username and password if provided
        if (config.getUsername() != null && !config.getUsername().isBlank()) {
            props.setProperty("user", config.getUsername());
        }
        if (config.getPassword() != null && !config.getPassword().isBlank()) {
            props.setProperty("password", config.getPassword());
        }

        // Set connection timeout
        props.setProperty("loginTimeout", String.valueOf(config.getConnectionTimeout()));

        // Additional SQL Server specific settings
        props.setProperty("encrypt", "true");
        props.setProperty("trustServerCertificate", "true"); // For dev environments
        props.setProperty("applicationName", "SQL Script Runner");

        try {
            Connection connection = DriverManager.getConnection(config.getConnectionString(), props);

            // Disable auto-commit for transaction control
            connection.setAutoCommit(false);

            logger.info("Database connection established successfully");
            return connection;

        } catch (SQLException e) {
            logger.error("Failed to create database connection: {}", e.getMessage());
            throw e;
        }
    }

    /**
     * Tests the database connection.
     *
     * @return true if connection is successful, false otherwise
     */
    public boolean testConnection() {
        try (Connection conn = createConnection()) {
            boolean isValid = conn.isValid(config.getConnectionTimeout());
            if (isValid) {
                logger.info("Database connection test successful");
            } else {
                logger.warn("Database connection test failed: connection is not valid");
            }
            return isValid;
        } catch (SQLException e) {
            logger.error("Database connection test failed", e);
            return false;
        }
    }

    /**
     * Gets the database product information.
     *
     * @return a string containing database product name and version
     * @throws SQLException if a database access error occurs
     */
    public String getDatabaseInfo() throws SQLException {
        try (Connection conn = createConnection()) {
            var metadata = conn.getMetaData();
            return String.format("%s %s",
                    metadata.getDatabaseProductName(),
                    metadata.getDatabaseProductVersion());
        }
    }

    public DatabaseConfig getConfig() {
        return config;
    }
}
