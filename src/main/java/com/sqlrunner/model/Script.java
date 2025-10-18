package com.sqlrunner.model;

import java.nio.file.Path;
import java.util.Objects;

/**
 * Represents a SQL script to be executed.
 * Contains the script file path, content, execution order, and metadata.
 */
public record Script(
    Path filePath,
    String content,
    int executionOrder,
    String description
) {
    public Script {
        Objects.requireNonNull(filePath, "File path cannot be null");
        Objects.requireNonNull(content, "Content cannot be null");
    }

    /**
     * Gets the script file name.
     */
    public String getFileName() {
        return filePath.getFileName().toString();
    }

    /**
     * Gets the absolute path of the script file.
     */
    public String getAbsolutePath() {
        return filePath.toAbsolutePath().toString();
    }

    @Override
    public String toString() {
        return String.format("Script[order=%d, file=%s]", executionOrder, getFileName());
    }
}
