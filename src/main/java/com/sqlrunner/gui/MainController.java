package com.sqlrunner.gui;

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
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;

import java.io.File;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Controller for the main GUI window.
 */
public class MainController {

    @FXML private TextField scriptDirectoryField;
    @FXML private TextField connectionStringField;
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Spinner<Integer> queryTimeoutSpinner;
    @FXML private Button browseButton;
    @FXML private Button testConnectionButton;
    @FXML private Button discoverButton;
    @FXML private Button executeButton;
    @FXML private TableView<Script> scriptsTable;
    @FXML private TableColumn<Script, Integer> orderColumn;
    @FXML private TableColumn<Script, String> fileNameColumn;
    @FXML private TableColumn<Script, String> descriptionColumn;
    @FXML private TextArea logArea;
    @FXML private ProgressBar progressBar;
    @FXML private Label statusLabel;
    @FXML private TableView<ExecutionResult> resultsTable;
    @FXML private TableColumn<ExecutionResult, String> resultScriptColumn;
    @FXML private TableColumn<ExecutionResult, String> resultStatusColumn;
    @FXML private TableColumn<ExecutionResult, String> resultDurationColumn;
    @FXML private TableColumn<ExecutionResult, String> resultRowsColumn;
    @FXML private TableColumn<ExecutionResult, String> resultErrorColumn;
    @FXML private Button exportJsonButton;
    @FXML private Button exportXmlButton;

    private ObservableList<Script> discoveredScripts = FXCollections.observableArrayList();
    private ObservableList<ExecutionResult> executionResults = FXCollections.observableArrayList();
    private BatchResult lastBatchResult;

    @FXML
    public void initialize() {
        // Initialize query timeout spinner
        SpinnerValueFactory<Integer> valueFactory =
                new SpinnerValueFactory.IntegerSpinnerValueFactory(10, 3600, 300, 10);
        queryTimeoutSpinner.setValueFactory(valueFactory);

        // Setup scripts table
        orderColumn.setCellValueFactory(new PropertyValueFactory<>("executionOrder"));
        fileNameColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(cellData.getValue().getFileName()));
        descriptionColumn.setCellValueFactory(new PropertyValueFactory<>("description"));

        scriptsTable.setItems(discoveredScripts);

        // Setup results table
        resultScriptColumn.setCellValueFactory(new PropertyValueFactory<>("scriptName"));
        resultStatusColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(cellData.getValue().getStatus().toString()));
        resultDurationColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(String.format("%.2fs", cellData.getValue().getDurationMs() / 1000.0)));
        resultRowsColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(String.valueOf(cellData.getValue().getRowsAffected())));
        resultErrorColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(cellData.getValue().getErrorMessage() != null ?
                        cellData.getValue().getErrorMessage() : ""));

        // Custom cell factory for status column (with colors)
        resultStatusColumn.setCellFactory(col -> new TableCell<ExecutionResult, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    if (item.equals("SUCCESS")) {
                        setStyle("-fx-text-fill: green; -fx-font-weight: bold;");
                    } else if (item.equals("FAILED")) {
                        setStyle("-fx-text-fill: red; -fx-font-weight: bold;");
                    } else if (item.equals("SKIPPED")) {
                        setStyle("-fx-text-fill: orange; -fx-font-weight: bold;");
                    }
                }
            }
        });

        resultsTable.setItems(executionResults);

        // Disable buttons initially
        executeButton.setDisable(true);
        exportJsonButton.setDisable(true);
        exportXmlButton.setDisable(true);

        log("Application started. Ready to execute SQL scripts.");
    }

    @FXML
    private void handleBrowse() {
        DirectoryChooser directoryChooser = new DirectoryChooser();
        directoryChooser.setTitle("Select Script Directory");

        File selectedDirectory = directoryChooser.showDialog(browseButton.getScene().getWindow());

        if (selectedDirectory != null) {
            scriptDirectoryField.setText(selectedDirectory.getAbsolutePath());
            log("Selected directory: " + selectedDirectory.getAbsolutePath());
        }
    }

    @FXML
    private void handleTestConnection() {
        String connectionString = connectionStringField.getText();
        String username = usernameField.getText();
        String password = passwordField.getText();

        if (connectionString.isEmpty()) {
            showError("Connection string is required");
            return;
        }

        testConnectionButton.setDisable(true);
        statusLabel.setText("Testing connection...");

        Task<Boolean> task = new Task<>() {
            @Override
            protected Boolean call() throws Exception {
                DatabaseConfig config = DatabaseConfig.builder()
                        .connectionString(connectionString)
                        .username(username)
                        .password(password)
                        .build();

                ConnectionFactory factory = new ConnectionFactory(config);
                return factory.testConnection();
            }
        };

        task.setOnSucceeded(e -> {
            boolean success = task.getValue();
            if (success) {
                log("✓ Database connection successful!");
                statusLabel.setText("Connected");
                showInfo("Connection Successful", "Database connection test passed.");
            } else {
                log("✗ Database connection failed!");
                statusLabel.setText("Connection failed");
                showError("Connection test failed");
            }
            testConnectionButton.setDisable(false);
        });

        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            log("✗ Connection error: " + ex.getMessage());
            statusLabel.setText("Connection error");
            showError("Connection error: " + ex.getMessage());
            testConnectionButton.setDisable(false);
        });

        new Thread(task).start();
    }

    @FXML
    private void handleDiscover() {
        String directory = scriptDirectoryField.getText();

        if (directory.isEmpty()) {
            showError("Please select a script directory");
            return;
        }

        discoverButton.setDisable(true);
        discoveredScripts.clear();
        statusLabel.setText("Discovering scripts...");

        Task<List<Script>> task = new Task<>() {
            @Override
            protected List<Script> call() throws Exception {
                ScriptDiscovery discovery = new ScriptDiscovery();
                return discovery.discoverScripts(directory);
            }
        };

        task.setOnSucceeded(e -> {
            List<Script> scripts = task.getValue();
            discoveredScripts.addAll(scripts);
            log("Discovered " + scripts.size() + " script(s)");
            statusLabel.setText("Found " + scripts.size() + " script(s)");

            executeButton.setDisable(scripts.isEmpty());
            discoverButton.setDisable(false);
        });

        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            log("Error discovering scripts: " + ex.getMessage());
            statusLabel.setText("Discovery failed");
            showError("Failed to discover scripts: " + ex.getMessage());
            discoverButton.setDisable(false);
        });

        new Thread(task).start();
    }

    @FXML
    private void handleExecute() {
        if (discoveredScripts.isEmpty()) {
            showError("No scripts to execute. Click 'Discover Scripts' first.");
            return;
        }

        String connectionString = connectionStringField.getText();
        String username = usernameField.getText();
        String password = passwordField.getText();
        int timeout = queryTimeoutSpinner.getValue();
        String directory = scriptDirectoryField.getText();

        if (connectionString.isEmpty()) {
            showError("Connection string is required");
            return;
        }

        executeButton.setDisable(true);
        discoverButton.setDisable(true);
        testConnectionButton.setDisable(true);
        executionResults.clear();
        statusLabel.setText("Executing scripts...");
        progressBar.setProgress(ProgressBar.INDETERMINATE_PROGRESS);

        Task<BatchResult> task = new Task<>() {
            @Override
            protected BatchResult call() throws Exception {
                DatabaseConfig config = DatabaseConfig.builder()
                        .connectionString(connectionString)
                        .username(username)
                        .password(password)
                        .queryTimeout(timeout)
                        .build();

                ConnectionFactory factory = new ConnectionFactory(config);
                BatchExecutor executor = new BatchExecutor(factory, timeout, true);

                return executor.executeBatch(List.copyOf(discoveredScripts), directory);
            }
        };

        task.setOnSucceeded(e -> {
            lastBatchResult = task.getValue();
            executionResults.addAll(lastBatchResult.getExecutionResults());

            log("════════════════════════════════════════");
            log("Batch execution completed");
            log("Total: " + lastBatchResult.getTotalScripts());
            log("Success: " + lastBatchResult.getSuccessfulScripts());
            log("Failed: " + lastBatchResult.getFailedScripts());
            log("Skipped: " + lastBatchResult.getSkippedScripts());
            log("Duration: " + (lastBatchResult.getTotalDurationMs() / 1000.0) + "s");
            log("Status: " + lastBatchResult.getOverallStatus());
            log("════════════════════════════════════════");

            statusLabel.setText("Execution completed: " + lastBatchResult.getOverallStatus());
            progressBar.setProgress(1.0);

            executeButton.setDisable(false);
            discoverButton.setDisable(false);
            testConnectionButton.setDisable(false);
            exportJsonButton.setDisable(false);
            exportXmlButton.setDisable(false);

            if (lastBatchResult.getFailedScripts() > 0) {
                showWarning("Execution Completed with Errors",
                        lastBatchResult.getFailedScripts() + " script(s) failed. Check the results table for details.");
            } else {
                showInfo("Execution Successful",
                        "All scripts executed successfully!");
            }
        });

        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            log("Execution error: " + ex.getMessage());
            statusLabel.setText("Execution failed");
            progressBar.setProgress(0);
            showError("Execution failed: " + ex.getMessage());

            executeButton.setDisable(false);
            discoverButton.setDisable(false);
            testConnectionButton.setDisable(false);
        });

        new Thread(task).start();
    }

    @FXML
    private void handleExportJson() {
        exportReport("json");
    }

    @FXML
    private void handleExportXml() {
        exportReport("xml");
    }

    private void exportReport(String format) {
        if (lastBatchResult == null) {
            showError("No execution results to export");
            return;
        }

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Save " + format.toUpperCase() + " Report");
        fileChooser.setInitialFileName("execution-report-" +
                DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").format(java.time.LocalDateTime.now()) +
                "." + format);
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(format.toUpperCase() + " Files", "*." + format));

        File file = fileChooser.showSaveDialog(exportJsonButton.getScene().getWindow());

        if (file != null) {
            try {
                if (format.equals("json")) {
                    JsonReporter reporter = new JsonReporter();
                    reporter.generateReport(lastBatchResult, file.getAbsolutePath());
                } else {
                    XmlReporter reporter = new XmlReporter();
                    reporter.generateReport(lastBatchResult, file.getAbsolutePath());
                }

                log("Report exported to: " + file.getAbsolutePath());
                showInfo("Export Successful", "Report saved to:\n" + file.getAbsolutePath());

            } catch (Exception e) {
                log("Export error: " + e.getMessage());
                showError("Failed to export report: " + e.getMessage());
            }
        }
    }

    private void log(String message) {
        Platform.runLater(() -> {
            logArea.appendText(message + "\n");
        });
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showInfo(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showWarning(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
