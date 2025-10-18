# SQL Script Runner & Batch Executor

A Java application for executing multiple SQL scripts against SQL Server databases with transaction management, detailed logging, and comprehensive error handling.

## Features

- **Batch Script Execution**: Execute multiple SQL scripts in a defined order
- **Transaction Management**: Each script runs in its own transaction
- **Error Handling**: Stop on first error with automatic rollback
- **Script Discovery**: Automatic discovery and ordering of SQL scripts
  - Numeric prefix ordering (e.g., `001_init.sql`, `002_tables.sql`)
  - Alphabetical ordering (fallback)
- **Detailed Reporting**: Generate JSON or XML execution reports
- **Comprehensive Logging**: Real-time logging with SLF4J and Logback
- **Dual Interface**: Both CLI and GUI applications
- **Connection Testing**: Verify database connectivity before execution

## Architecture

### Core Components

- **Model Layer** (`com.sqlrunner.model`)
  - `Script`: Represents a SQL script with metadata
  - `ExecutionResult`: Contains execution details for a single script
  - `BatchResult`: Aggregates all execution results
  - `ExecutionStatus`: Enum for script execution states

- **Database Layer** (`com.sqlrunner.db`)
  - `ConnectionFactory`: Manages SQL Server connections
  - `TransactionManager`: Handles transaction lifecycle
  - `DatabaseConfig`: Connection configuration

- **Parser Layer** (`com.sqlrunner.parser`)
  - `ScriptDiscovery`: Discovers and orders SQL scripts

- **Core Execution** (`com.sqlrunner.core`)
  - `ScriptExecutor`: Executes individual scripts
  - `BatchExecutor`: Orchestrates batch execution

- **Reporting** (`com.sqlrunner.reporter`)
  - `JsonReporter`: Generates JSON execution reports
  - `XmlReporter`: Generates XML execution reports

- **Interfaces**
  - `CliRunner`: Command-line interface
  - `GuiApplication`: JavaFX graphical interface

## Requirements

- Java 17 or higher
- Maven 3.6 or higher
- SQL Server database (2012 or newer)

## Building the Project

```bash
cd sql-script-runner
mvn clean package
```

This will create:
- `target/sql-runner-cli.jar` - CLI executable JAR
- `target/sql-script-runner-1.0.0.jar` - Main JAR

## Usage

### Command-Line Interface (CLI)

#### Basic Usage

```bash
java -jar target/sql-runner-cli.jar [OPTIONS] <script-directory>
```

#### Options

- `-c, --connection <string>` - Database connection string (required)
- `-u, --username <string>` - Database username
- `-p, --password <string>` - Database password (interactive prompt)
- `-o, --output <path>` - Output file path for report
- `-f, --format <json|xml>` - Report format (default: json)
- `-t, --timeout <seconds>` - Query timeout in seconds (default: 300)
- `--test-connection` - Test database connection and exit
- `--dry-run` - List scripts without executing
- `-v, --verbose` - Enable verbose output
- `-h, --help` - Show help message

#### Examples

**Execute scripts with JSON report:**
```bash
java -jar target/sql-runner-cli.jar \
  -c "jdbc:sqlserver://localhost:1433;databaseName=mydb" \
  -u sa \
  -p \
  -f json \
  ./sample-scripts
```

**Test database connection:**
```bash
java -jar target/sql-runner-cli.jar \
  -c "jdbc:sqlserver://localhost:1433;databaseName=mydb" \
  -u sa \
  -p \
  --test-connection \
  ./sample-scripts
```

**Dry run to preview scripts:**
```bash
java -jar target/sql-runner-cli.jar \
  -c "jdbc:sqlserver://localhost:1433;databaseName=mydb" \
  --dry-run \
  ./sample-scripts
```

### Graphical User Interface (GUI)

#### Running the GUI

```bash
mvn javafx:run
```

Or with the JAR:
```bash
java --module-path /path/to/javafx-sdk/lib \
     --add-modules javafx.controls,javafx.fxml \
     -cp target/sql-script-runner-1.0.0.jar \
     com.sqlrunner.gui.GuiApplication
```

#### GUI Features

1. **Connection Configuration**
   - Enter connection string, username, and password
   - Test connection before execution
   - Configure query timeout

2. **Script Discovery**
   - Browse and select script directory
   - Discover and preview scripts
   - View script order and descriptions

3. **Execution**
   - Execute all scripts with progress tracking
   - View real-time execution log
   - Monitor individual script results

4. **Results & Reports**
   - View detailed execution results in table
   - Export reports to JSON or XML
   - Color-coded status indicators

## SQL Script Format

### Script Naming Convention

Scripts are executed in order based on their filenames:

- **Numeric Prefix** (recommended): `001_create_tables.sql`, `002_insert_data.sql`
- **Alphabetical**: Scripts without numeric prefixes are sorted alphabetically

### Script Metadata

Add descriptions to scripts using comments:

```sql
-- Description: Create user tables and indexes
-- This script sets up the user management schema

CREATE TABLE Users (
    UserID INT PRIMARY KEY,
    Username NVARCHAR(50) NOT NULL
);
```

### Batch Separators

The runner supports SQL Server batch separators:

```sql
CREATE TABLE Table1 (...);
GO

CREATE TABLE Table2 (...);
GO
```

## Transaction Management

- **One Transaction Per Script**: Each script executes in its own transaction
- **Automatic Commit**: Successful scripts are committed immediately
- **Automatic Rollback**: Failed scripts are rolled back
- **Stop on First Error**: Execution stops when a script fails; remaining scripts are skipped

## Logging

Logs are written to:
- `logs/sql-runner.log` - General application logs
- `logs/execution.log` - Detailed execution logs

### Log Levels

- **INFO**: General execution progress
- **DEBUG**: Detailed execution information
- **ERROR**: Errors and stack traces
- **WARN**: Warnings and non-critical issues

## Execution Reports

### JSON Report Format

```json
{
  "batchStartTime": "2025-01-15T10:30:00.000",
  "batchEndTime": "2025-01-15T10:30:15.234",
  "totalDurationMs": 15234,
  "totalScripts": 4,
  "successfulScripts": 3,
  "failedScripts": 1,
  "skippedScripts": 0,
  "overallStatus": "FAILED",
  "databaseUrl": "jdbc:sqlserver://localhost:1433",
  "scriptDirectory": "/path/to/scripts",
  "executionResults": [
    {
      "scriptName": "001_init.sql",
      "scriptPath": "/path/to/scripts/001_init.sql",
      "status": "SUCCESS",
      "startTime": "2025-01-15T10:30:00.000",
      "endTime": "2025-01-15T10:30:05.123",
      "durationMs": 5123,
      "rowsAffected": 10,
      "transactionCommitted": true
    }
  ]
}
```

### XML Report Format

Reports are also available in XML format with the same structure.

## Sample Scripts

Sample SQL scripts are provided in the `sample-scripts/` directory:

1. `001_create_database.sql` - Create sample database
2. `002_create_tables.sql` - Create Users and Orders tables
3. `003_insert_data.sql` - Insert sample data
4. `004_create_views.sql` - Create reporting views

## Testing

Run unit tests:
```bash
mvn test
```

Run integration tests (requires SQL Server):
```bash
mvn verify
```

## Configuration

### Connection String Format

```
jdbc:sqlserver://<host>:<port>;databaseName=<database>;[additional_options]
```

Examples:
```
jdbc:sqlserver://localhost:1433;databaseName=mydb
jdbc:sqlserver://server.example.com:1433;databaseName=prod;encrypt=true
jdbc:sqlserver://localhost:1433;databaseName=test;integratedSecurity=true
```

### Logback Configuration

Customize logging by editing `src/main/resources/logback.xml`:

```xml
<configuration>
    <appender name="FILE" class="ch.qos.logback.core.FileAppender">
        <file>logs/sql-runner.log</file>
        ...
    </appender>
</configuration>
```

## Error Handling

### Common Issues

**Connection Failed**
- Verify connection string format
- Check SQL Server is running and accessible
- Verify username/password
- Check firewall settings

**Script Execution Failed**
- Check SQL syntax
- Verify database permissions
- Review error message in logs or report
- Check script dependencies (execution order)

**Timeout Errors**
- Increase query timeout with `-t` option
- Optimize slow SQL queries
- Check database performance

## Contributing

1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Add tests
5. Submit a pull request

## License

This project is licensed under the MIT License.

## Authors

- SQL Script Runner Team

## Changelog

### Version 1.0.0 (2025-01-15)
- Initial release
- CLI and GUI interfaces
- SQL Server support
- Transaction management
- JSON and XML reporting
- Comprehensive logging
