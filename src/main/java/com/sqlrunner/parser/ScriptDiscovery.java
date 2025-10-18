package com.sqlrunner.parser;

import com.sqlrunner.model.Script;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Discovers and orders SQL scripts in a directory.
 * Supports ordering by numeric prefix (e.g., 001_init.sql, 002_tables.sql)
 * or alphabetically if no numeric prefix is found.
 */
public class ScriptDiscovery {

    private static final Logger logger = LoggerFactory.getLogger(ScriptDiscovery.class);
    private static final Pattern NUMERIC_PREFIX_PATTERN = Pattern.compile("^(\\d+).*\\.sql$");
    private static final String SQL_EXTENSION = ".sql";

    /**
     * Discovers all SQL scripts in the specified directory.
     *
     * @param directoryPath the path to the directory containing SQL scripts
     * @return a list of Script objects ordered by execution sequence
     * @throws IOException if there's an error reading the directory or files
     */
    public List<Script> discoverScripts(String directoryPath) throws IOException {
        Path directory = Paths.get(directoryPath);

        if (!Files.exists(directory)) {
            throw new IOException("Directory does not exist: " + directoryPath);
        }

        if (!Files.isDirectory(directory)) {
            throw new IOException("Path is not a directory: " + directoryPath);
        }

        logger.info("Discovering SQL scripts in directory: {}", directory.toAbsolutePath());

        List<Path> sqlFiles = findSqlFiles(directory);

        if (sqlFiles.isEmpty()) {
            logger.warn("No SQL files found in directory: {}", directoryPath);
            return new ArrayList<>();
        }

        logger.info("Found {} SQL file(s)", sqlFiles.size());

        // Order files
        List<Path> orderedFiles = orderFiles(sqlFiles);

        // Create Script objects
        List<Script> scripts = new ArrayList<>();
        for (int i = 0; i < orderedFiles.size(); i++) {
            Path filePath = orderedFiles.get(i);
            String content = Files.readString(filePath);
            String description = extractDescription(content);

            Script script = new Script(filePath, content, i + 1, description);
            scripts.add(script);

            logger.debug("Discovered script {}: {}", i + 1, filePath.getFileName());
        }

        return scripts;
    }

    /**
     * Finds all .sql files in the directory (non-recursive).
     */
    private List<Path> findSqlFiles(Path directory) throws IOException {
        try (Stream<Path> paths = Files.list(directory)) {
            return paths
                    .filter(Files::isRegularFile)
                    .filter(path -> path.toString().toLowerCase().endsWith(SQL_EXTENSION))
                    .collect(Collectors.toList());
        }
    }

    /**
     * Orders files by numeric prefix if present, otherwise alphabetically.
     */
    private List<Path> orderFiles(List<Path> files) {
        // Check if all files have numeric prefixes
        boolean allHaveNumericPrefix = files.stream()
                .allMatch(path -> hasNumericPrefix(path.getFileName().toString()));

        if (allHaveNumericPrefix && !files.isEmpty()) {
            logger.debug("Ordering scripts by numeric prefix");
            return files.stream()
                    .sorted(Comparator.comparingInt(this::extractNumericPrefix))
                    .collect(Collectors.toList());
        } else {
            logger.debug("Ordering scripts alphabetically");
            return files.stream()
                    .sorted(Comparator.comparing(path -> path.getFileName().toString()))
                    .collect(Collectors.toList());
        }
    }

    /**
     * Checks if a filename has a numeric prefix.
     */
    private boolean hasNumericPrefix(String filename) {
        Matcher matcher = NUMERIC_PREFIX_PATTERN.matcher(filename);
        return matcher.matches();
    }

    /**
     * Extracts the numeric prefix from a filename.
     */
    private int extractNumericPrefix(Path path) {
        String filename = path.getFileName().toString();
        Matcher matcher = NUMERIC_PREFIX_PATTERN.matcher(filename);
        if (matcher.matches()) {
            return Integer.parseInt(matcher.group(1));
        }
        return Integer.MAX_VALUE; // Fallback for files without prefix
    }

    /**
     * Extracts description from SQL comments at the beginning of the file.
     * Looks for lines starting with -- Description: or similar patterns.
     */
    private String extractDescription(String content) {
        if (content == null || content.isBlank()) {
            return "";
        }

        String[] lines = content.split("\\r?\\n");
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.startsWith("-- Description:")) {
                return trimmed.substring("-- Description:".length()).trim();
            } else if (trimmed.startsWith("-- DESC:")) {
                return trimmed.substring("-- DESC:".length()).trim();
            } else if (trimmed.startsWith("/*") && trimmed.contains("Description:")) {
                int start = trimmed.indexOf("Description:") + "Description:".length();
                int end = trimmed.indexOf("*/");
                if (end > start) {
                    return trimmed.substring(start, end).trim();
                }
            }
        }

        return ""; // No description found
    }
}
