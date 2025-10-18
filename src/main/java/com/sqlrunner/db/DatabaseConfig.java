package com.sqlrunner.db;

import java.util.Objects;

/**
 * Configuration for database connection.
 */
public class DatabaseConfig {

    private final String connectionString;
    private final String username;
    private final String password;
    private final int connectionTimeout;
    private final int queryTimeout;

    private DatabaseConfig(Builder builder) {
        this.connectionString = builder.connectionString;
        this.username = builder.username;
        this.password = builder.password;
        this.connectionTimeout = builder.connectionTimeout;
        this.queryTimeout = builder.queryTimeout;
    }

    public String getConnectionString() {
        return connectionString;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    public int getConnectionTimeout() {
        return connectionTimeout;
    }

    public int getQueryTimeout() {
        return queryTimeout;
    }

    /**
     * Creates a masked version of the connection string for logging (hides password).
     */
    public String getMaskedConnectionString() {
        if (connectionString == null) {
            return null;
        }
        return connectionString.replaceAll("(?i)(password|pwd)=([^;]+)", "$1=***");
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private String connectionString;
        private String username;
        private String password;
        private int connectionTimeout = 30; // seconds
        private int queryTimeout = 300; // seconds (5 minutes)

        public Builder connectionString(String connectionString) {
            this.connectionString = connectionString;
            return this;
        }

        public Builder username(String username) {
            this.username = username;
            return this;
        }

        public Builder password(String password) {
            this.password = password;
            return this;
        }

        public Builder connectionTimeout(int connectionTimeout) {
            this.connectionTimeout = connectionTimeout;
            return this;
        }

        public Builder queryTimeout(int queryTimeout) {
            this.queryTimeout = queryTimeout;
            return this;
        }

        public DatabaseConfig build() {
            Objects.requireNonNull(connectionString, "Connection string cannot be null");
            return new DatabaseConfig(this);
        }
    }

    @Override
    public String toString() {
        return "DatabaseConfig{" +
                "connectionString='" + getMaskedConnectionString() + '\'' +
                ", connectionTimeout=" + connectionTimeout +
                ", queryTimeout=" + queryTimeout +
                '}';
    }
}
