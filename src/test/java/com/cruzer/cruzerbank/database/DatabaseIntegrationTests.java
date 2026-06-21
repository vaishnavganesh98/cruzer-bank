package com.cruzer.cruzerbank.database;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("Database Integration Tests")
class DatabaseIntegrationTests {

    @Autowired
    private DataSource dataSource;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private static final String TEST_TABLE_NAME = "integration_test_table";

    @BeforeEach
    void setUp() {
        try {
            jdbcTemplate.update("DROP TABLE IF EXISTS " + TEST_TABLE_NAME);
        } catch (Exception e) {
            // Table doesn't exist, skip
        }
    }

    @Test
    @DisplayName("Should create table using JdbcTemplate")
    void testCreateTable() {
        assertDoesNotThrow(() -> {
            String createTableSQL = "CREATE TABLE " + TEST_TABLE_NAME + 
                " (id INT PRIMARY KEY, name VARCHAR(100), email VARCHAR(100))";
            jdbcTemplate.update(createTableSQL);
            
            assertTrue(tableExists(), "Table should exist after creation");
        });
    }

    @Test
    @DisplayName("Should insert data using JdbcTemplate")
    void testInsertData() {
        assertDoesNotThrow(() -> {
            createTestTable();
            
            jdbcTemplate.update(
                "INSERT INTO " + TEST_TABLE_NAME + " (id, name, email) VALUES (?, ?, ?)",
                1, "John Doe", "john@example.com"
            );
            
            Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM " + TEST_TABLE_NAME,
                Integer.class
            );
            assertEquals(1, count, "Should have one row");
        });
    }

    @Test
    @DisplayName("Should query data using JdbcTemplate")
    void testQueryData() {
        assertDoesNotThrow(() -> {
            createTestTable();
            jdbcTemplate.update(
                "INSERT INTO " + TEST_TABLE_NAME + " (id, name, email) VALUES (?, ?, ?)",
                1, "Alice", "alice@example.com"
            );
            
            String name = jdbcTemplate.queryForObject(
                "SELECT name FROM " + TEST_TABLE_NAME + " WHERE id = ?",
                String.class,
                1
            );
            assertEquals("Alice", name, "Should retrieve correct name");
        });
    }

    @Test
    @DisplayName("Should update data using JdbcTemplate")
    void testUpdateData() {
        assertDoesNotThrow(() -> {
            createTestTable();
            jdbcTemplate.update(
                "INSERT INTO " + TEST_TABLE_NAME + " (id, name, email) VALUES (?, ?, ?)",
                1, "Bob", "bob@example.com"
            );
            
            jdbcTemplate.update(
                "UPDATE " + TEST_TABLE_NAME + " SET email = ? WHERE id = ?",
                "newemail@example.com", 1
            );
            
            String email = jdbcTemplate.queryForObject(
                "SELECT email FROM " + TEST_TABLE_NAME + " WHERE id = ?",
                String.class,
                1
            );
            assertEquals("newemail@example.com", email, "Email should be updated");
        });
    }

    @Test
    @DisplayName("Should delete data using JdbcTemplate")
    void testDeleteData() {
        assertDoesNotThrow(() -> {
            createTestTable();
            jdbcTemplate.update(
                "INSERT INTO " + TEST_TABLE_NAME + " (id, name, email) VALUES (?, ?, ?)",
                1, "Charlie", "charlie@example.com"
            );
            
            jdbcTemplate.update("DELETE FROM " + TEST_TABLE_NAME + " WHERE id = ?", 1);
            
            Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM " + TEST_TABLE_NAME,
                Integer.class
            );
            assertEquals(0, count, "Row should be deleted");
        });
    }

    @Test
    @DisplayName("Should handle PreparedStatement correctly")
    void testPreparedStatement() throws SQLException {
        createTestTable();
        
        try (Connection connection = dataSource.getConnection();
             PreparedStatement pstmt = connection.prepareStatement(
                "INSERT INTO " + TEST_TABLE_NAME + " (id, name, email) VALUES (?, ?, ?)")) {
            
            pstmt.setInt(1, 1);
            pstmt.setString(2, "Test User");
            pstmt.setString(3, "test@example.com");
            
            int rowsAffected = pstmt.executeUpdate();
            assertEquals(1, rowsAffected, "One row should be inserted");
        }
    }

    @Test
    @DisplayName("Should handle batch operations")
    void testBatchOperations() {
        assertDoesNotThrow(() -> {
            createTestTable();
            
            String[] sqls = {
                "INSERT INTO " + TEST_TABLE_NAME + " (id, name, email) VALUES (1, 'User1', 'user1@example.com')",
                "INSERT INTO " + TEST_TABLE_NAME + " (id, name, email) VALUES (2, 'User2', 'user2@example.com')",
                "INSERT INTO " + TEST_TABLE_NAME + " (id, name, email) VALUES (3, 'User3', 'user3@example.com')"
            };
            
            int[] results = jdbcTemplate.batchUpdate(sqls);
            assertEquals(3, results.length, "Should execute 3 statements");
            
            Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM " + TEST_TABLE_NAME,
                Integer.class
            );
            assertEquals(3, count, "Should have 3 rows");
        });
    }

    @Test
    @DisplayName("Should handle ResultSet correctly")
    void testResultSet() throws SQLException {
        createTestTable();
        
        try (Connection connection = dataSource.getConnection()) {
            var stmt = connection.createStatement();
            stmt.execute("INSERT INTO " + TEST_TABLE_NAME + " (id, name, email) VALUES (1, 'Test', 'test@example.com')");
            
            ResultSet rs = stmt.executeQuery("SELECT * FROM " + TEST_TABLE_NAME);
            assertTrue(rs.next(), "ResultSet should have at least one row");
            assertEquals(1, rs.getInt("id"), "ID should be 1");
            assertEquals("Test", rs.getString("name"), "Name should be Test");
        }
    }

    @Test
    @DisplayName("Should handle null values correctly")
    void testNullValues() {
        assertDoesNotThrow(() -> {
            createTestTable();
            
            jdbcTemplate.update(
                "INSERT INTO " + TEST_TABLE_NAME + " (id, name, email) VALUES (?, ?, ?)",
                1, "NoEmail", null
            );
            
            String email = jdbcTemplate.queryForObject(
                "SELECT email FROM " + TEST_TABLE_NAME + " WHERE id = ?",
                String.class,
                1
            );
            assertNull(email, "Email should be null");
        });
    }

    @Test
    @DisplayName("Should handle exceptions in database operations")
    void testExceptionHandling() {
        assertThrows(Exception.class, () -> {
            jdbcTemplate.queryForObject("SELECT * FROM non_existing_table", String.class);
        }, "Should throw exception for non-existing table");
    }

    @Test
    @DisplayName("Should handle concurrent database operations")
    void testConcurrentDatabaseOperations() throws InterruptedException {
        createTestTable();
        
        Thread t1 = new Thread(() -> {
            for (int i = 1; i <= 5; i++) {
                jdbcTemplate.update(
                    "INSERT INTO " + TEST_TABLE_NAME + " (id, name, email) VALUES (?, ?, ?)",
                    i, "User" + i, "user" + i + "@example.com"
                );
            }
        });
        
        Thread t2 = new Thread(() -> {
            for (int i = 6; i <= 10; i++) {
                jdbcTemplate.update(
                    "INSERT INTO " + TEST_TABLE_NAME + " (id, name, email) VALUES (?, ?, ?)",
                    i, "User" + i, "user" + i + "@example.com"
                );
            }
        });
        
        t1.start();
        t2.start();
        t1.join();
        t2.join();
        
        Integer count = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM " + TEST_TABLE_NAME,
            Integer.class
        );
        assertEquals(10, count, "Should have 10 rows from concurrent operations");
    }

    private void createTestTable() {
        String createTableSQL = "CREATE TABLE " + TEST_TABLE_NAME + 
            " (id INT PRIMARY KEY, name VARCHAR(100), email VARCHAR(100))";
        jdbcTemplate.update(createTableSQL);
    }

    private boolean tableExists() {
        try {
            Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_NAME = ?",
                Integer.class,
                TEST_TABLE_NAME.toUpperCase()
            );
            return count != null && count > 0;
        } catch (Exception e) {
            return false;
        }
    }
}
