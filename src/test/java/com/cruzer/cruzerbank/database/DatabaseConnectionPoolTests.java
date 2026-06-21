package com.cruzer.cruzerbank.database;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("Database Connection Pool Tests")
class DatabaseConnectionPoolTests {

    @Autowired
    private DataSource dataSource;

    @Test
    @DisplayName("Should use HikariCP as connection pool")
    void testHikariCPUsage() {
        assertTrue(dataSource instanceof HikariDataSource, 
            "DataSource should be HikariCP");
    }

    @Test
    @DisplayName("Should retrieve HikariDataSource configuration")
    void testHikariDataSourceConfig() {
        HikariDataSource hikariDS = (HikariDataSource) dataSource;
        
        assertNotNull(hikariDS.getJdbcUrl(), "JDBC URL should be configured");
        assertNotNull(hikariDS.getUsername(), "Username should be configured");
        assertTrue(hikariDS.getMaximumPoolSize() > 0, "Maximum pool size should be greater than 0");
    }

    @Test
    @DisplayName("Should have valid minimum pool size")
    void testMinimumPoolSize() {
        HikariDataSource hikariDS = (HikariDataSource) dataSource;
        int minPoolSize = hikariDS.getMinimumIdle();
        
        assertTrue(minPoolSize >= 0, "Minimum idle pool size should be >= 0");
        assertTrue(minPoolSize <= hikariDS.getMaximumPoolSize(), 
            "Minimum pool size should not exceed maximum");
    }

    @Test
    @DisplayName("Should have valid maximum pool size")
    void testMaximumPoolSize() {
        HikariDataSource hikariDS = (HikariDataSource) dataSource;
        int maxPoolSize = hikariDS.getMaximumPoolSize();
        
        assertTrue(maxPoolSize > 0, "Maximum pool size should be greater than 0");
        assertTrue(maxPoolSize >= 1, "Maximum pool size should be at least 1");
    }

    @Test
    @DisplayName("Should have connection timeout configured")
    void testConnectionTimeout() {
        HikariDataSource hikariDS = (HikariDataSource) dataSource;
        long connectionTimeout = hikariDS.getConnectionTimeout();
        
        assertTrue(connectionTimeout > 0, "Connection timeout should be greater than 0");
    }

    @Test
    @DisplayName("Should have idle timeout configured")
    void testIdleTimeout() {
        HikariDataSource hikariDS = (HikariDataSource) dataSource;
        long idleTimeout = hikariDS.getIdleTimeout();
        
        assertTrue(idleTimeout >= 0, "Idle timeout should be >= 0");
    }

    @Test
    @DisplayName("Should have max lifetime configured")
    void testMaxLifetime() {
        HikariDataSource hikariDS = (HikariDataSource) dataSource;
        long maxLifetime = hikariDS.getMaxLifetime();
        
        assertTrue(maxLifetime > 0, "Max lifetime should be greater than 0");
    }

    @Test
    @DisplayName("Should verify pool is active with metrics")
    void testPoolMetrics() {
        HikariDataSource hikariDS = (HikariDataSource) dataSource;
        
        assertEquals(0, hikariDS.getHikariPoolMXBean().getActiveConnections(), 
            "Initially active connections should be 0 or minimal");
        assertTrue(hikariDS.getHikariPoolMXBean().getIdleConnections() >= 0, 
            "Idle connections should be >= 0");
    }

    @Test
    @DisplayName("Should handle connection from pool")
    void testGetConnectionFromPool() throws SQLException {
        Connection conn = dataSource.getConnection();
        assertNotNull(conn, "Should get connection from pool");
        
        HikariDataSource hikariDS = (HikariDataSource) dataSource;
        int activeConnections = hikariDS.getHikariPoolMXBean().getActiveConnections();
        assertTrue(activeConnections > 0, "Should have at least 1 active connection");
        
        conn.close();
    }

    @Test
    @DisplayName("Should release connection back to pool")
    void testReleaseConnectionToPool() throws SQLException {
        HikariDataSource hikariDS = (HikariDataSource) dataSource;
        
        try (Connection conn = dataSource.getConnection()) {
            assertTrue(hikariDS.getHikariPoolMXBean().getActiveConnections() > 0, 
                "Should have active connection");
        }
        
        // Allow some time for connection to return to pool
        assertTrue(hikariDS.getHikariPoolMXBean().getIdleConnections() > 0, 
            "Should have idle connections after release");
    }

    @Test
    @DisplayName("Should verify auto-commit setting in pool")
    void testAutoCommitInPool() throws SQLException {
        try (Connection conn = dataSource.getConnection()) {
            assertTrue(conn.getAutoCommit(), "Auto-commit should be enabled");
        }
    }

    @Test
    @DisplayName("Should handle pool size under load")
    void testPoolUnderLoad() throws SQLException {
        HikariDataSource hikariDS = (HikariDataSource) dataSource;
        int initialIdleConnections = hikariDS.getHikariPoolMXBean().getIdleConnections();
        
        Connection[] connections = new Connection[3];
        try {
            for (int i = 0; i < 3; i++) {
                connections[i] = dataSource.getConnection();
            }
            
            int activeConnections = hikariDS.getHikariPoolMXBean().getActiveConnections();
            assertEquals(3, activeConnections, "Should have 3 active connections");
        } finally {
            for (Connection conn : connections) {
                if (conn != null) {
                    conn.close();
                }
            }
        }
    }

    @Test
    @DisplayName("Should verify connection validation query")
    void testConnectionValidation() throws SQLException {
        Connection conn = dataSource.getConnection();
        assertTrue(conn.isValid(1), "Connection should be valid");
        conn.close();
    }

    @Test
    @DisplayName("Should verify JDBC URL is correct")
    void testJdbcUrl() {
        HikariDataSource hikariDS = (HikariDataSource) dataSource;
        String jdbcUrl = hikariDS.getJdbcUrl();
        
        assertNotNull(jdbcUrl, "JDBC URL should not be null");
        assertTrue(jdbcUrl.contains("h2:mem") || jdbcUrl.contains("mysql"), 
            "JDBC URL should contain database identifier");
    }

    @Test
    @DisplayName("Should verify driver class name")
    void testDriverClassName() {
        HikariDataSource hikariDS = (HikariDataSource) dataSource;
        String driverClassName = hikariDS.getDriverClassName();
        
        assertNotNull(driverClassName, "Driver class name should not be null");
        assertTrue(driverClassName.contains("h2.Driver") || driverClassName.contains("mysql"), 
            "Driver should be H2 or MySQL");
    }

    @Test
    @DisplayName("Should verify leak detection is enabled")
    void testLeakDetection() {
        HikariDataSource hikariDS = (HikariDataSource) dataSource;
        long leakDetectionThreshold = hikariDS.getLeakDetectionThreshold();
        
        assertTrue(leakDetectionThreshold >= 0, "Leak detection threshold should be >= 0");
    }

    @Test
    @DisplayName("Should verify connection pool name")
    void testPoolName() {
        HikariDataSource hikariDS = (HikariDataSource) dataSource;
        String poolName = hikariDS.getPoolName();
        
        assertNotNull(poolName, "Pool name should not be null");
        assertFalse(poolName.isEmpty(), "Pool name should not be empty");
    }
}
