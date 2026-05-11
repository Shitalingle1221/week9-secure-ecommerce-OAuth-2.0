package com.ecommerce.security.multitenancy;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
@RequiredArgsConstructor
@Slf4j
public class TenantAwareConnectionPool {

    private final MultiTenantDataSourceRouter dataSourceRouter;
    private final ApplicationInstanceConfig instanceConfig;
    
    private static final Logger log = LoggerFactory.getLogger(TenantAwareConnectionPool.class);
    
    private final Logger logger = log;
    
    // Connection tracking per tenant
    private final Map<String, AtomicInteger> connectionCounts = new ConcurrentHashMap<>();
    private final Map<String, AtomicInteger> activeConnections = new ConcurrentHashMap<>();
    
    // Pool statistics
    private final Map<String, PoolStats> poolStats = new ConcurrentHashMap<>();
    
    /**
     * Get connection for current tenant
     */
    public Connection getConnection() throws SQLException {
        String tenant = TenantContext.getCurrentTenant();
        String instance = TenantContext.getCurrentInstance();
        
        if (tenant == null) {
            throw new SQLException("No tenant context available");
        }
        
        // Check connection limits
        if (exceedsConnectionLimit(tenant)) {
            throw new SQLException("Connection limit exceeded for tenant: " + tenant);
        }
        
        DataSource dataSource = dataSourceRouter.getTenantDataSource(tenant);
        Connection connection = dataSource.getConnection();
        
        // Track connection
        incrementConnectionCount(tenant);
        trackConnectionUsage(tenant, instance);
        
        logger.debug("Created connection for tenant: {} on instance: {}", tenant, instance);
        
        return new TenantAwareConnection(connection, tenant, this);
    }
    
    /**
     * Get connection for specific tenant
     */
    public Connection getConnection(String tenantId) throws SQLException {
        String originalTenant = TenantContext.getCurrentTenant();
        try {
            TenantContext.setCurrentTenant(tenantId);
            return getConnection();
        } finally {
            TenantContext.setCurrentTenant(originalTenant);
        }
    }
    
    /**
     * Release connection back to pool
     */
    public void releaseConnection(String tenantId, Connection connection) {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            logger.warn("Error closing connection for tenant {}: {}", tenantId, e.getMessage());
        } finally {
            decrementConnectionCount(tenantId);
            updatePoolStats(tenantId);
        }
    }
    
    private boolean exceedsConnectionLimit(String tenant) {
        int currentCount = connectionCounts.getOrDefault(tenant, new AtomicInteger(0)).get();
        int maxConnections = instanceConfig.getMaxConnections();
        
        // Check per-tenant limit (1/4 of total for shared instances)
        int tenantLimit = instanceConfig.isShared() ? maxConnections / 4 : maxConnections;
        
        return currentCount >= tenantLimit;
    }
    
    private void incrementConnectionCount(String tenant) {
        connectionCounts.putIfAbsent(tenant, new AtomicInteger(0));
        activeConnections.putIfAbsent(tenant, new AtomicInteger(0));
        
        connectionCounts.get(tenant).incrementAndGet();
        activeConnections.get(tenant).incrementAndGet();
    }
    
    private void decrementConnectionCount(String tenant) {
        if (activeConnections.containsKey(tenant)) {
            int count = activeConnections.get(tenant).decrementAndGet();
            if (count < 0) {
                activeConnections.get(tenant).set(0);
            }
        }
    }
    
    private void trackConnectionUsage(String tenant, String instance) {
        String key = instance + ":" + tenant;
        poolStats.putIfAbsent(key, new PoolStats());
        poolStats.get(key).incrementUsage();
    }
    
    private void updatePoolStats(String tenant) {
        String instance = TenantContext.getCurrentInstance();
        String key = instance + ":" + tenant;
        
        if (poolStats.containsKey(key)) {
            poolStats.get(key).incrementClosed();
        }
    }
    
    /**
     * Get connection statistics
     */
    public Map<String, Object> getConnectionStatistics() {
        Map<String, Object> stats = new ConcurrentHashMap<>();
        
        // Total connections
        int totalConnections = connectionCounts.values().stream()
                .mapToInt(AtomicInteger::get)
                .sum();
        int totalActive = activeConnections.values().stream()
                .mapToInt(AtomicInteger::get)
                .sum();
        
        stats.put("totalConnections", totalConnections);
        stats.put("totalActiveConnections", totalActive);
        stats.put("maxConnections", instanceConfig.getMaxConnections());
        stats.put("connectionUtilization", (double) totalActive / instanceConfig.getMaxConnections() * 100);
        
        // Per-tenant stats
        Map<String, Object> tenantStats = new ConcurrentHashMap<>();
        for (String tenant : connectionCounts.keySet()) {
            Map<String, Object> tenantInfo = new ConcurrentHashMap<>();
            tenantInfo.put("totalConnections", connectionCounts.get(tenant).get());
            tenantInfo.put("activeConnections", activeConnections.get(tenant).get());
            tenantInfo.put("maxConnections", instanceConfig.isShared() ? 
                    instanceConfig.getMaxConnections() / 4 : instanceConfig.getMaxConnections());
            tenantStats.put(tenant, tenantInfo);
        }
        stats.put("tenantStats", tenantStats);
        
        // Pool stats
        stats.put("poolStats", poolStats);
        
        return stats;
    }
    
    /**
     * Reset connection statistics
     */
    public void resetStatistics() {
        connectionCounts.clear();
        activeConnections.clear();
        poolStats.clear();
        logger.info("Reset connection pool statistics");
    }
    
    /**
     * Health check for connection pools
     */
    public Map<String, Boolean> healthCheck() {
        Map<String, Boolean> healthStatus = new ConcurrentHashMap<>();
        
        for (String tenant : connectionCounts.keySet()) {
            try {
                Connection connection = getConnection(tenant);
                if (connection != null && !connection.isClosed()) {
                    healthStatus.put(tenant, true);
                    connection.close();
                } else {
                    healthStatus.put(tenant, false);
                }
            } catch (SQLException e) {
                healthStatus.put(tenant, false);
                logger.warn("Health check failed for tenant {}: {}", tenant, e.getMessage());
            }
        }
        
        return healthStatus;
    }
    
    /**
     * Pool statistics inner class
     */
    private static class PoolStats {
        private final AtomicInteger totalUsage = new AtomicInteger(0);
        private final AtomicInteger totalClosed = new AtomicInteger(0);
        private volatile long lastUsed = System.currentTimeMillis();
        
        public void incrementUsage() {
            totalUsage.incrementAndGet();
            lastUsed = System.currentTimeMillis();
        }
        
        public void incrementClosed() {
            totalClosed.incrementAndGet();
        }
        
        public int getTotalUsage() {
            return totalUsage.get();
        }
        
        public int getTotalClosed() {
            return totalClosed.get();
        }
        
        public long getLastUsed() {
            return lastUsed;
        }
    }
}
