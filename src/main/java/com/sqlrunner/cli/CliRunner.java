package com.sqlrunner.cli;

import com.sqlrunner.core.BatchExecutor;
import com.sqlrunner.db.ConnectionFactory;
import com.sqlrunner.db.DatabaseConfig;
import com.sqlrunner.model.BatchResult;
import com.sqlrunner.model.ExecutionResult;
import com.sqlrunner.model.ExecutionStatus;
import com.sqlrunner.model.Script;
import com.sqlrunner.parser.ScriptDiscovery;
import com.sqlrunner.reporter.JsonReporter;
import com.sqlrunner.reporter.XmlReporter;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.Callable;

/**
 * Command-line interface for the SQL Script Runner.
 */
@Command(
        name = "sql-runner",
        version = "1.0.0",
        description = "Execute multiple SQL scripts with transaction management and detailed logging",
        mixinStandardHelpOptions = true
)
public class CliRunner implements Callable<Integer> {

    @Parameters(
            index = "0",
            description = "Directory containing SQL scripts to execute"
    )
    private File scriptDirectory;

    @Option(
            names = {"-c", "--connection"},
            description = "Database connection string (e.g., jdbc:sqlserver://localhost:1433;databaseName=mydb)",
            required = true
    )
    private String connectionString;

    @Option(
            names = {"-u", "--username"},
            description = "Database username"
    )
    private String username;

    @Option(
            names = {"-p", "--password"},
            description = "Database password",
            interactive = true
    )
    private String password;

    @Option(
            names = {"-o", "--output"},
            description = "Output file path for execution report (default: execution-report-<timestamp>.<format>)"
    )
    private String outputPath;

    @Option(
            names = {"-f", "--format"},
            description = "Report format: json or xml (default: json)",
            defaultValue = "json"
    )
    private String format;

    @Option(
            names = {"-t", "--timeout"},
            description = "Query timeout in seconds (default: 300)",
            defaultValue = "300"
    )
    private int queryTimeout;

    @Option(
            names = {"--test-connection"},
            description = "Test database connection and exit"
    )
    private boolean testConnection;

    @Option(
            names = {"--dry-run"},
            description = "List scripts that would be executed without running them"
    )
    private boolean dryRun;

    @Option(
            names = {"-v", "--verbose"},
            description = "Enable verbose output"
    )
    private boolean verbose;

    private static final DateTimeFormatter TIMESTAMP_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    @Override
    public Integer call() throws Exception {
        printBanner();

        // Validate script directory
        if (!scriptDirectory.exists()) {
            System.err.println("Error: Script directory does not exist: " + scriptDirectory);
            return 1;
        }

        if (!scriptDirectory.isDirectory()) {
            System.err.println("Error: Path is not a directory: " + scriptDirectory);
            return 1;
        }

        // Build database config
        DatabaseConfig dbConfig = DatabaseConfig.builder()
                .connectionString(connectionString)
                .username(username)
                .password(password)
                .connectionTimeout(30)
                .queryTimeout(queryTimeout)
                .build();

        ConnectionFactory connectionFactory = new ConnectionFactory(dbConfig);

        // Test connection if requested
        if (testConnection) {
            return testDatabaseConnection(connectionFactory);
        }

        // Discover scripts
        System.out.println("\nDiscovering SQL scripts in: " + scriptDirectory.getAbsolutePath());
        ScriptDiscovery scriptDiscovery = new ScriptDiscovery();
        List<Script> scripts = scriptDiscovery.discoverScripts(scriptDirectory.getAbsolutePath());

        if (scripts.isEmpty()) {
            System.out.println("No SQL scripts found in directory.");
            return 0;
        }

        System.out.println("Found " + scripts.size() + " script(s):");
        for (Script script : scripts) {
            System.out.printf("  [%d] %s%s%n",
                    script.executionOrder(),
                    script.getFileName(),
                    script.description().isEmpty() ? "" : " - " + script.description());
        }

        // Dry run mode
        if (dryRun) {
            System.out.println("\nDry run mode - no scripts executed.");
            return 0;
        }

        // Execute batch
        System.out.println("\nExecuting scripts...");
        System.out.println("=".repeat(80));

        BatchExecutor batchExecutor = new BatchExecutor(connectionFactory, queryTimeout, true);
        BatchResult batchResult = batchExecutor.executeBatch(scripts, scriptDirectory.getAbsolutePath());

        System.out.println("=".repeat(80));

        // Print execution summary
        printExecutionSummary(batchResult);

        // Generate report
        String reportPath = generateReport(batchResult);

        // Return exit code based on execution status
        if (batchResult.getFailedScripts() > 0) {
            System.err.println("\n\u274C Batch execution FAILED");
            return 1;
        } else {
            System.out.println("\n\u2713 Batch execution SUCCESSFUL");
            return 0;
        }
    }

    private void printBanner() {
        System.out.println("""
                ╔═══════════════════════════════════════════════════════════════╗
                ║          SQL Script Runner & Batch Executor v1.0.0           ║
                ╚═══════════════════════════════════════════════════════════════╝
                """);
    }

    private int testDatabaseConnection(ConnectionFactory connectionFactory) {
        System.out.println("Testing database connection...");

        try {
            String dbInfo = connectionFactory.getDatabaseInfo();
            System.out.println("\u2713 Connection successful!");
            System.out.println("Database: " + dbInfo);
            return 0;
        } catch (Exception e) {
            System.err.println("\u274C Connection failed: " + e.getMessage());
            if (verbose) {
                e.printStackTrace();
            }
            return 1;
        }
    }

    private void printExecutionSummary(BatchResult batchResult) {
        System.out.println("\nEXECUTION SUMMARY");
        System.out.println("-".repeat(80));
        System.out.printf("Total Scripts:      %d%n", batchResult.getTotalScripts());
        System.out.printf("Successful:         %d%n", batchResult.getSuccessfulScripts());
        System.out.printf("Failed:             %d%n", batchResult.getFailedScripts());
        System.out.printf("Skipped:            %d%n", batchResult.getSkippedScripts());
        System.out.printf("Total Duration:     %.2f seconds%n", batchResult.getTotalDurationMs() / 1000.0);
        System.out.printf("Overall Status:     %s%n", batchResult.getOverallStatus());

        if (batchResult.getErrorSummary() != null) {
            System.out.printf("Error Summary:      %s%n", batchResult.getErrorSummary());
        }

        System.out.println("-".repeat(80));

        // Print individual script results if verbose
        if (verbose) {
            System.out.println("\nDETAILED RESULTS");
            System.out.println("-".repeat(80));
            for (ExecutionResult result : batchResult.getExecutionResults()) {
                String statusIcon = switch (result.getStatus()) {
                    case SUCCESS -> "\u2713";
                    case FAILED -> "\u274C";
                    case SKIPPED -> "\u26A0";
                    default -> "?";
                };

                System.out.printf("%s [%s] %s (%.2fs)%n",
                        statusIcon,
                        result.getStatus(),
                        result.getScriptName(),
                        result.getDurationMs() / 1000.0);

                if (result.getStatus() == ExecutionStatus.SUCCESS) {
                    System.out.printf("   Rows affected: %d%n", result.getRowsAffected());
                } else if (result.getStatus() == ExecutionStatus.FAILED) {
                    System.out.printf("   Error: %s%n", result.getErrorMessage());
                    if (result.getSqlState() != null) {
                        System.out.printf("   SQL State: %s, Error Code: %d%n",
                                result.getSqlState(), result.getErrorCode());
                    }
                }
            }
            System.out.println("-".repeat(80));
        }
    }

    private String generateReport(BatchResult batchResult) throws Exception {
        // Determine output path
        String path = outputPath;
        if (path == null) {
            String timestamp = java.time.LocalDateTime.now().format(TIMESTAMP_FORMAT);
            path = "execution-report-" + timestamp + "." + format.toLowerCase();
        }

        System.out.println("\nGenerating " + format.toUpperCase() + " report: " + path);

        // Generate report based on format
        if (format.equalsIgnoreCase("xml")) {
            XmlReporter xmlReporter = new XmlReporter();
            xmlReporter.generateReport(batchResult, path);
        } else {
            JsonReporter jsonReporter = new JsonReporter();
            jsonReporter.generateReport(batchResult, path);
        }

        System.out.println("Report generated successfully: " + Paths.get(path).toAbsolutePath());
        return path;
    }

    public static void main(String[] args) {
        int exitCode = new CommandLine(new CliRunner()).execute(args);
        System.exit(exitCode);
    }
}
