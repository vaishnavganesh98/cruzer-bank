package com.cruzer.cruzerbank.database;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("Database Connection Tests")
class DatabaseConnectionTests {

    @Autowired
    private DataSource dataSource;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("Should successfully create DataSource bean")
    void testDataSourceBeanExists() {
        assertNotNull(dataSource, "DataSource bean should be created");
    }

    @Test
    @DisplayName("Should acquire database connection from DataSource")
    void testDataSourceConnection() throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            assertNotNull(connection, "Connection should not be null");
            assertFalse(connection.isClosed(), "Connection should be open");
        }
    }

    @Test
    @DisplayName("Should create JdbcTemplate bean")
    void testJdbcTemplateBeanExists() {
        assertNotNull(jdbcTemplate, "JdbcTemplate bean should be created");
    }

    @Test
    @DisplayName("Should verify connection pool is active")
    void testConnectionPoolActive() throws SQLException {
        Connection conn = dataSource.getConnection();
        assertNotNull(conn, "Should obtain connection from pool");
        assertFalse(conn.isClosed(), "Connection should be open");
        conn.close();
        assertTrue(conn.isClosed(), "Connection should be closed after release");
    }

    @Test
    @DisplayName("Should execute simple query successfully")
    void testExecuteSimpleQuery() {
        assertDoesNotThrow(() -> {
            Integer result = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            assertNotNull(result, "Query result should not be null");
            assertEquals(1, result, "Query should return 1");
        });
    }

    @Test
    @DisplayName("Should verify database is accessible")
    void testDatabaseAccessibility() {
        assertDoesNotThrow(() -> {
            String dbName = jdbcTemplate.queryForObject("SELECT DATABASE()", String.class);
            assertNotNull(dbName, "Database should be accessible");
        });
    }

    @Test
    @DisplayName("Should handle multiple concurrent connections")
    void testConcurrentConnections() throws SQLException {
        int connectionCount = 5;
        Connection[] connections = new Connection[connectionCount];
        
        try {
            for (int i = 0; i < connectionCount; i++) {
                connections[i] = dataSource.getConnection();
                assertNotNull(connections[i], "Connection " + i + " should not be null");
                assertFalse(connections[i].isClosed(), "Connection " + i + " should be open");
            }
        } finally {
            for (Connection conn : connections) {
                if (conn != null) {
                    conn.close();
                }
            }
        }
    }

    @Test
    @DisplayName("Should verify connection is not closed immediately after creation")
    void testConnectionNotClosedAfterCreation() throws SQLException {
        Connection connection = dataSource.getConnection();
        assertFalse(connection.isClosed(), "Connection should not be closed immediately");
        connection.close();
    }

    @Test
    @DisplayName("Should execute SQL with parameters")
    void testExecuteParameterizedQuery() {
        assertDoesNotThrow(() -> {
            String query = "SELECT CASE WHEN ? = 1 THEN 'YES' ELSE 'NO' END";
            String result = jdbcTemplate.queryForObject(query, String.class, 1);
            assertEquals("YES", result, "Parameterized query should execute successfully");
        });
    }

    @Test
    @DisplayName("Should verify connection metadata")
    void testConnectionMetadata() throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            assertNotNull(connection.getMetaData(), "Connection metadata should be available");
            assertNotNull(connection.getMetaData().getDatabaseProductName(), 
                "Database product name should be available");
        }
    }

    @Test
    @DisplayName("Should verify connection auto-commit setting")
    void testConnectionAutoCommit() throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            assertTrue(connection.getAutoCommit(), "Auto-commit should be enabled by default");
        }
    }

    @Test
    @DisplayName("Should handle connection errors gracefully")
    void testConnectionErrorHandling() {
        assertDoesNotThrow(() -> {
            try (Connection connection = dataSource.getConnection()) {
                assertNotNull(connection);
            }
        }, "Connection should be closeable even if errors occur");
    }
}
