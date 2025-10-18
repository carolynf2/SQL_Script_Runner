package com.sqlrunner.parser;

import com.sqlrunner.model.Script;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for ScriptDiscovery.
 */
class ScriptDiscoveryTest {

    @Test
    void testDiscoverScriptsWithNumericPrefix(@TempDir Path tempDir) throws IOException {
        // Create test SQL files with numeric prefixes
        Files.writeString(tempDir.resolve("001_first.sql"), "SELECT 1;");
        Files.writeString(tempDir.resolve("002_second.sql"), "SELECT 2;");
        Files.writeString(tempDir.resolve("003_third.sql"), "SELECT 3;");

        ScriptDiscovery discovery = new ScriptDiscovery();
        List<Script> scripts = discovery.discoverScripts(tempDir.toString());

        assertEquals(3, scripts.size(), "Should find 3 scripts");

        // Verify order
        assertEquals("001_first.sql", scripts.get(0).getFileName());
        assertEquals("002_second.sql", scripts.get(1).getFileName());
        assertEquals("003_third.sql", scripts.get(2).getFileName());

        // Verify execution order numbers
        assertEquals(1, scripts.get(0).executionOrder());
        assertEquals(2, scripts.get(1).executionOrder());
        assertEquals(3, scripts.get(2).executionOrder());
    }

    @Test
    void testDiscoverScriptsAlphabetically(@TempDir Path tempDir) throws IOException {
        // Create test SQL files without numeric prefixes
        Files.writeString(tempDir.resolve("create_tables.sql"), "CREATE TABLE test;");
        Files.writeString(tempDir.resolve("insert_data.sql"), "INSERT INTO test VALUES (1);");
        Files.writeString(tempDir.resolve("alter_schema.sql"), "ALTER TABLE test ADD COLUMN id INT;");

        ScriptDiscovery discovery = new ScriptDiscovery();
        List<Script> scripts = discovery.discoverScripts(tempDir.toString());

        assertEquals(3, scripts.size(), "Should find 3 scripts");

        // Verify alphabetical order
        assertEquals("alter_schema.sql", scripts.get(0).getFileName());
        assertEquals("create_tables.sql", scripts.get(1).getFileName());
        assertEquals("insert_data.sql", scripts.get(2).getFileName());
    }

    @Test
    void testDiscoverScriptsWithDescription(@TempDir Path tempDir) throws IOException {
        // Create script with description
        String scriptContent = """
                -- Description: Create user table
                CREATE TABLE Users (
                    UserID INT PRIMARY KEY
                );
                """;
        Files.writeString(tempDir.resolve("001_users.sql"), scriptContent);

        ScriptDiscovery discovery = new ScriptDiscovery();
        List<Script> scripts = discovery.discoverScripts(tempDir.toString());

        assertEquals(1, scripts.size());
        assertEquals("Create user table", scripts.get(0).description());
    }

    @Test
    void testEmptyDirectory(@TempDir Path tempDir) throws IOException {
        ScriptDiscovery discovery = new ScriptDiscovery();
        List<Script> scripts = discovery.discoverScripts(tempDir.toString());

        assertTrue(scripts.isEmpty(), "Should return empty list for empty directory");
    }

    @Test
    void testNonExistentDirectory() {
        ScriptDiscovery discovery = new ScriptDiscovery();

        assertThrows(IOException.class, () -> {
            discovery.discoverScripts("/non/existent/path");
        }, "Should throw IOException for non-existent directory");
    }

    @Test
    void testIgnoresNonSqlFiles(@TempDir Path tempDir) throws IOException {
        // Create various files
        Files.writeString(tempDir.resolve("001_script.sql"), "SELECT 1;");
        Files.writeString(tempDir.resolve("002_script.txt"), "Not SQL");
        Files.writeString(tempDir.resolve("README.md"), "# README");

        ScriptDiscovery discovery = new ScriptDiscovery();
        List<Script> scripts = discovery.discoverScripts(tempDir.toString());

        assertEquals(1, scripts.size(), "Should only find .sql files");
        assertEquals("001_script.sql", scripts.get(0).getFileName());
    }

    @Test
    void testScriptContentIsLoaded(@TempDir Path tempDir) throws IOException {
        String sqlContent = "CREATE TABLE test (id INT);";
        Files.writeString(tempDir.resolve("001_test.sql"), sqlContent);

        ScriptDiscovery discovery = new ScriptDiscovery();
        List<Script> scripts = discovery.discoverScripts(tempDir.toString());

        assertEquals(1, scripts.size());
        assertEquals(sqlContent, scripts.get(0).content());
    }
}
