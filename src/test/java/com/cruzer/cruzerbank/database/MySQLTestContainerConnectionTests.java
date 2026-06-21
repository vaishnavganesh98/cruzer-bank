package com.cruzer.cruzerbank.database;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Testcontainers
@DisplayName("MySQL TestContainer Connection Tests")
class MySQLTestContainerConnectionTests {

    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0")
        .withDatabaseName("testdb")
        .withUsername("test")
        .withPassword("test");

    @DynamicPropertySource
    static void setProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
        registry.add("spring.datasource.driver-class-name", () -> "com.mysql.cj.jdbc.Driver");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
        registry.add("spring.jpa.database-platform", () -> "org.hibernate.dialect.MySQL8Dialect");
    }

    @Autowired
    private DataSource dataSource;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("Should connect to MySQLContainer database")
    void testMySQLContainerConnection() throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            assertNotNull(connection, "Connection should not be null");
            assertFalse(connection.isClosed(), "Connection should be open");
            assertTrue(connection.isValid(1), "Connection should be valid");
        }
    }

    @Test
    @DisplayName("Should verify MySQL database version")
    void testMySQLVersion() {
        assertDoesNotThrow(() -> {
            String version = jdbcTemplate.queryForObject("SELECT VERSION()", String.class);
            assertNotNull(version, "MySQL version should be retrievable");
            assertTrue(version.contains("8.0"), "MySQL version should be 8.0");
        });
    }

    @Test
    @DisplayName("Should create and query test table")
    void testCreateAndQueryTable() {
        assertDoesNotThrow(() -> {
            jdbcTemplate.update("CREATE TABLE IF NOT EXISTS test_connection (id INT PRIMARY KEY, name VARCHAR(255))");
            jdbcTemplate.update("INSERT INTO test_connection VALUES (?, ?)", 1, "Test");
            
            Integer result = jdbcTemplate.queryForObject(
                "SELECT id FROM test_connection WHERE name = ?", 
                Integer.class, 
                "Test"
            );
            
            assertEquals(1, result, "Should retrieve inserted row");
            jdbcTemplate.update("DROP TABLE test_connection");
        });
    }

    @Test
    @DisplayName("Should verify database name in TestContainer")
    void testDatabaseName() {
        assertDoesNotThrow(() -> {
            String dbName = jdbcTemplate.queryForObject("SELECT DATABASE()", String.class);
            assertEquals("testdb", dbName, "Database name should be testdb");
        });
    }

    @Test
    @DisplayName("Should handle transactions in MySQL")
    void testTransactionHandling() throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            assertFalse(connection.getAutoCommit(), "Auto-commit should be disabled");
            connection.rollback();
            assertTrue(connection.getAutoCommit(), "Auto-commit should be reset after rollback");
        }
    }

    @Test
    @DisplayName("Should verify MySQL charset configuration")
    void testMySQLCharset() {
        assertDoesNotThrow(() -> {
            String charset = jdbcTemplate.queryForObject("SELECT @@character_set_client", String.class);
            assertNotNull(charset, "Character set should be configured");
        });
    }

    @Test
    @DisplayName("Should perform bulk operations in MySQL")
    void testBulkOperations() {
        assertDoesNotThrow(() -> {
            jdbcTemplate.update("CREATE TABLE IF NOT EXISTS bulk_test (id INT PRIMARY KEY, value VARCHAR(100))");
            
            for (int i = 1; i <= 10; i++) {
                jdbcTemplate.update("INSERT INTO bulk_test VALUES (?, ?)", i, "value_" + i);
            }
            
            Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM bulk_test", Integer.class);
            assertEquals(10, count, "Should insert 10 rows");
            
            jdbcTemplate.update("DROP TABLE bulk_test");
        });
    }

    @Test
    @DisplayName("Should verify connection pool size")
    void testConnectionPoolConfiguration() throws SQLException {
        int validConnections = 0;
        try (Connection connection1 = dataSource.getConnection();
             Connection connection2 = dataSource.getConnection()) {
            
            if (connection1.isValid(1)) validConnections++;
            if (connection2.isValid(1)) validConnections++;
            
            assertEquals(2, validConnections, "Both connections should be valid");
        }
    }
}
