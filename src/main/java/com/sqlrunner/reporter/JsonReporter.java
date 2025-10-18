package com.sqlrunner.reporter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.sqlrunner.model.BatchResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Generates JSON reports of batch execution results.
 */
public class JsonReporter {

    private static final Logger logger = LoggerFactory.getLogger(JsonReporter.class);
    private final ObjectMapper objectMapper;

    public JsonReporter() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
        this.objectMapper.enable(SerializationFeature.INDENT_OUTPUT);
        this.objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    /**
     * Generates a JSON report and writes it to a file.
     *
     * @param batchResult the batch execution result
     * @param outputPath the path where the JSON file should be written
     * @throws IOException if there's an error writing the file
     */
    public void generateReport(BatchResult batchResult, String outputPath) throws IOException {
        Path path = Paths.get(outputPath);
        File file = path.toFile();

        // Create parent directories if they don't exist
        File parentDir = file.getParentFile();
        if (parentDir != null && !parentDir.exists()) {
            boolean created = parentDir.mkdirs();
            if (created) {
                logger.debug("Created directory: {}", parentDir.getAbsolutePath());
            }
        }

        logger.info("Generating JSON report: {}", path.toAbsolutePath());

        objectMapper.writeValue(file, batchResult);

        logger.info("JSON report generated successfully: {} ({} bytes)",
                path.toAbsolutePath(), file.length());
    }

    /**
     * Converts a BatchResult to a JSON string.
     *
     * @param batchResult the batch execution result
     * @return JSON string representation
     * @throws IOException if there's an error during serialization
     */
    public String toJson(BatchResult batchResult) throws IOException {
        return objectMapper.writeValueAsString(batchResult);
    }

    /**
     * Converts a BatchResult to a pretty-printed JSON string.
     *
     * @param batchResult the batch execution result
     * @return pretty-printed JSON string
     * @throws IOException if there's an error during serialization
     */
    public String toPrettyJson(BatchResult batchResult) throws IOException {
        return objectMapper.writerWithDefaultPrettyPrinter()
                .writeValueAsString(batchResult);
    }
}
