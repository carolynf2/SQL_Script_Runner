# Quick Start Guide

Get started with SQL Script Runner in 5 minutes!

## Prerequisites

- Java 17+ installed
- Maven 3.6+ installed
- SQL Server database accessible

## Step 1: Build the Project

```bash
cd sql-script-runner
mvn clean package
```

This creates `target/sql-runner-cli.jar`.

## Step 2: Prepare Your Connection String

Format:
```
jdbc:sqlserver://<host>:<port>;databaseName=<database>
```

Example:
```
jdbc:sqlserver://localhost:1433;databaseName=mydb
```

## Step 3: Test Your Database Connection

```bash
java -jar target/sql-runner-cli.jar \
  -c "jdbc:sqlserver://localhost:1433;databaseName=mydb" \
  -u your_username \
  -p \
  --test-connection \
  ./sample-scripts
```

Enter your password when prompted.

## Step 4: Run Sample Scripts (CLI)

```bash
java -jar target/sql-runner-cli.jar \
  -c "jdbc:sqlserver://localhost:1433;databaseName=master" \
  -u your_username \
  -p \
  -f json \
  -o my-report.json \
  ./sample-scripts
```

This will:
1. Create a sample database (SampleDB)
2. Create tables (Users, Orders)
3. Insert sample data
4. Create views
5. Generate a JSON report (my-report.json)

## Step 5: Run the GUI

```bash
mvn javafx:run
```

Then:
1. Enter your connection string
2. Enter username/password
3. Click "Test Connection"
4. Browse and select script directory
5. Click "Discover Scripts"
6. Click "Execute All Scripts"
7. View results in the "Execution Results" tab

## Common Connection Strings

**Local SQL Server with Windows Authentication:**
```
jdbc:sqlserver://localhost:1433;databaseName=mydb;integratedSecurity=true
```

**Remote SQL Server with SQL Authentication:**
```
jdbc:sqlserver://server.example.com:1433;databaseName=prod;encrypt=true;trustServerCertificate=false
```

**SQL Server Express:**
```
jdbc:sqlserver://localhost\\SQLEXPRESS:1433;databaseName=mydb
```

## Tips

- **Script Naming**: Use numeric prefixes (001_, 002_, etc.) to control execution order
- **Dry Run**: Use `--dry-run` to preview scripts without executing
- **Verbose Mode**: Add `-v` for detailed console output
- **Timeout**: Increase timeout for long-running scripts: `-t 600` (10 minutes)

## Next Steps

- Read the full [README.md](README.md) for detailed documentation
- Review sample scripts in `sample-scripts/` directory
- Check execution logs in `logs/` directory
- Explore JSON/XML reports for detailed execution information

## Troubleshooting

**Connection Refused**
- Verify SQL Server is running
- Check firewall allows connections on port 1433
- Verify connection string format

**Authentication Failed**
- Verify username and password
- Check user has required permissions
- For Windows auth, ensure user is in correct domain

**Script Failed**
- Check logs in `logs/execution.log`
- Review error in execution report
- Verify SQL syntax
- Check database permissions

## Support

For issues and questions, please refer to the README.md or check the project repository.
