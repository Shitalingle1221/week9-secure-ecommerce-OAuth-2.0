package com.ecommerce.security.multitenancy;

import com.zaxxer.hikari.HikariDataSource;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import jakarta.annotation.PostConstruct;

import javax.sql.DataSource;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Component
@RequiredArgsConstructor
@Slf4j
public class TenantHealthMonitor {

    private final LoadBalancerConfig loadBalancerConfig;
    private final TenantRoutingService tenantRoutingService;
    private final MultiTenantDataSourceRouter dataSourceRouter;

    private RestTemplate restTemplate;

    // Health tracking
    private final Map<String, TenantHealth> tenantHealthMap =
            new ConcurrentHashMap<>();

    private final Map<String, InstanceHealth> instanceHealthMap =
            new ConcurrentHashMap<>();

    // Config
    private static final int MAX_FAILED_ATTEMPTS = 3;

    @PostConstruct
    public void init() {

        SimpleClientHttpRequestFactory factory =
                new SimpleClientHttpRequestFactory();

        factory.setConnectTimeout(5000);
        factory.setReadTimeout(5000);

        this.restTemplate = new RestTemplate(factory);

        log.info("TenantHealthMonitor initialized");
    }

    /**
     * Main health check
     */
    @Scheduled(fixedRate = 30000)
    public void performHealthCheck() {

        log.info("Starting comprehensive health check");

        try {

            checkInstanceHealth();

            checkTenantHealth();

            updateRoutingBasedOnHealth();

            log.info(
                    "Health check completed. Healthy instances: {}, Healthy tenants: {}",
                    getHealthyInstanceCount(),
                    getHealthyTenantCount()
            );

        } catch (Exception e) {

            log.error(
                    "Error during health check",
                    e
            );
        }
    }

    /**
     * Check application instances
     */
    private void checkInstanceHealth() {

        List<String> instances =
                loadBalancerConfig.getInstances();

        for (String instance : instances) {

            InstanceHealth health =
                    instanceHealthMap.getOrDefault(
                            instance,
                            new InstanceHealth(instance)
                    );

            try {

                String healthUrl =
                        "http://" +
                                instance +
                                "/api/actuator/health";

                log.info(
                        "Checking health for instance: {}",
                        healthUrl
                );

                Map<String, Object> response =
                        restTemplate.getForObject(
                                healthUrl,
                                Map.class
                        );

                if (response != null) {

                    Object status =
                            response.get("status");

                    if (status != null &&
                            "UP".equalsIgnoreCase(
                                    status.toString()
                            )) {

                        health.markHealthy();

                        log.info(
                                "Instance {} is healthy",
                                instance
                        );

                    } else {

                        health.markUnhealthy(
                                "Invalid status: " + status
                        );

                        log.warn(
                                "Instance {} returned status {}",
                                instance,
                                status
                        );
                    }

                } else {

                    health.markUnhealthy(
                            "Null response"
                    );

                    log.warn(
                            "Instance {} returned null response",
                            instance
                    );
                }

            } catch (Exception e) {

                health.markUnhealthy(
                        e.getMessage()
                );

                log.error(
                        "Health check failed for instance {}: {}",
                        instance,
                        e.getMessage()
                );
            }

            instanceHealthMap.put(
                    instance,
                    health
            );
        }
    }

    /**
     * Check tenant datasource health
     */
    private void checkTenantHealth() {

    	Map<Object, DataSource> dataSources =
    	        dataSourceRouter.getResolvedDataSources();

        for (String tenant :
                loadBalancerConfig
                        .getTenantRouting()
                        .keySet()) {

            TenantHealth health =
                    tenantHealthMap.getOrDefault(
                            tenant,
                            new TenantHealth(tenant)
                    );

            try {

                Object dsObject =
                        dataSources.get(tenant);

                if (!(dsObject instanceof DataSource dataSource)) {

                    health.markUnhealthy(
                            "Datasource not found"
                    );

                    log.warn(
                            "Datasource missing for tenant {}",
                            tenant
                    );

                    tenantHealthMap.put(
                            tenant,
                            health
                    );

                    continue;
                }

                boolean validConnection =
                        isConnectionHealthy(
                                dataSource
                        );

                boolean hikariHealthy =
                        isHikariHealthy(
                                dataSource
                        );

                if (validConnection && hikariHealthy) {

                    health.markHealthy();

                    log.info(
                            "Tenant {} is healthy",
                            tenant
                    );

                } else {

                    String reason =
                            String.format(
                                    "Connection: %s, Pool: %s",
                                    validConnection
                                            ? "Healthy"
                                            : "Unhealthy",
                                    hikariHealthy
                                            ? "Healthy"
                                            : "Unhealthy"
                            );

                    health.markUnhealthy(
                            reason
                    );

                    log.warn(
                            "Tenant {} health check failed: {}",
                            tenant,
                            reason
                    );
                }

            } catch (Exception e) {

                health.markUnhealthy(
                        e.getMessage()
                );

                log.error(
                        "Tenant health check failed for {}: {}",
                        tenant,
                        e.getMessage()
                );
            }

            tenantHealthMap.put(
                    tenant,
                    health
            );
        }
    }

    /**
     * Validate DB connection
     */
    private boolean isConnectionHealthy(
            DataSource dataSource
    ) {

        try (
                Connection connection =
                        dataSource.getConnection()
        ) {

            return connection.isValid(2);

        } catch (Exception e) {

            return false;
        }
    }

    /**
     * Validate Hikari pool
     */
    private boolean isHikariHealthy(
            DataSource dataSource
    ) {

        try {

            if (dataSource instanceof HikariDataSource hikari) {

                return hikari.isRunning();
            }

            return true;

        } catch (Exception e) {

            return false;
        }
    }

    /**
     * Reroute unhealthy tenants
     */
    private void updateRoutingBasedOnHealth() {

        List<String> healthyInstances =
                getHealthyInstances();

        if (healthyInstances.isEmpty()) {

            log.error(
                    "No healthy instances available"
            );

            return;
        }

        Map<String, String> tenantRouting =
                loadBalancerConfig.getTenantRouting();

        for (
                Map.Entry<String, String> entry :
                new HashMap<>(tenantRouting).entrySet()
        ) {

            String tenant =
                    entry.getKey();

            String assignedInstance =
                    entry.getValue();

            if (!healthyInstances.contains(
                    assignedInstance
            )) {

                String newInstance =
                        tenantRoutingService
                                .routeToInstance(
                                        tenant
                                );

                log.warn(
                        "Tenant {} moved from {} to {}",
                        tenant,
                        assignedInstance,
                        newInstance
                );

                tenantRouting.put(
                        tenant,
                        newInstance
                );
            }
        }
    }

    /**
     * Get instance health
     */
    public InstanceHealth getInstanceHealth(
            String instanceId
    ) {

        if (instanceId == null) {
            return null;
        }

        return instanceHealthMap.getOrDefault(
                instanceId,
                new InstanceHealth(instanceId)
        );
    }

    /**
     * Get tenant health
     */
    public TenantHealth getTenantHealth(
            String tenantId
    ) {

        if (tenantId == null) {
            return null;
        }

        return tenantHealthMap.getOrDefault(
                tenantId,
                new TenantHealth(tenantId)
        );
    }

    /**
     * System health summary
     */
    public Map<String, Object> getSystemHealth() {

        Map<String, Object> health =
                new HashMap<>();

        health.put(
                "status",
                getHealthyInstances().isEmpty()
                        ? "DOWN"
                        : "UP"
        );

        health.put(
                "timestamp",
                LocalDateTime.now()
        );

        health.put(
                "healthyInstances",
                getHealthyInstanceCount()
        );

        health.put(
                "healthyTenants",
                getHealthyTenantCount()
        );

        health.put(
                "instanceDetails",
                instanceHealthMap
        );

        health.put(
                "tenantDetails",
                tenantHealthMap
        );

        return health;
    }

    /**
     * Health summary
     */
    public Map<String, Object> getHealthSummary() {

        Map<String, Object> summary =
                new HashMap<>();

        summary.put(
                "systemStatus",
                getHealthyInstances().isEmpty()
                        ? "DOWN"
                        : "UP"
        );

        summary.put(
                "healthyInstances",
                getHealthyInstanceCount()
        );

        summary.put(
                "healthyTenants",
                getHealthyTenantCount()
        );

        summary.put(
                "totalInstances",
                loadBalancerConfig.getInstances().size()
        );

        summary.put(
                "totalTenants",
                loadBalancerConfig.getTenantRouting().size()
        );

        summary.put(
                "lastCheck",
                LocalDateTime.now()
        );

        return summary;
    }

    /**
     * Healthy instances
     */
    private List<String> getHealthyInstances() {

        return instanceHealthMap
                .entrySet()
                .stream()
                .filter(
                        entry ->
                                entry
                                        .getValue()
                                        .isHealthy()
                )
                .map(Map.Entry::getKey)
                .toList();
    }

    /**
     * Healthy tenants
     */
    private List<String> getHealthyTenants() {

        return tenantHealthMap
                .entrySet()
                .stream()
                .filter(
                        entry ->
                                entry
                                        .getValue()
                                        .isHealthy()
                )
                .map(Map.Entry::getKey)
                .toList();
    }

    private int getHealthyInstanceCount() {

        return (int)
                instanceHealthMap
                        .values()
                        .stream()
                        .filter(
                                InstanceHealth::isHealthy
                        )
                        .count();
    }

    private int getHealthyTenantCount() {

        return (int)
                tenantHealthMap
                        .values()
                        .stream()
                        .filter(
                                TenantHealth::isHealthy
                        )
                        .count();
    }

    /**
     * Reset monitoring
     */
    public void resetHealthMonitoring() {

        tenantHealthMap.clear();

        instanceHealthMap.clear();

        log.info(
                "Health monitoring reset"
        );
    }

    /**
     * Tenant Health
     */
    public static class TenantHealth {

        private final String tenantId;

        private boolean healthy = true;

        private String lastIssue;

        private LocalDateTime lastCheck =
                LocalDateTime.now();

        private int consecutiveFailures = 0;

        public TenantHealth(
                String tenantId
        ) {

            this.tenantId = tenantId;
        }

        public void markHealthy() {

            this.healthy = true;

            this.lastIssue = null;

            this.consecutiveFailures = 0;

            this.lastCheck =
                    LocalDateTime.now();
        }

        public void markUnhealthy(
                String reason
        ) {

            this.healthy = false;

            this.lastIssue = reason;

            this.consecutiveFailures++;

            this.lastCheck =
                    LocalDateTime.now();
        }

        public boolean isHealthy() {

            return healthy &&
                    consecutiveFailures <
                            MAX_FAILED_ATTEMPTS;
        }

        public String getTenantId() {
            return tenantId;
        }

        public boolean isHealthyStatus() {
            return healthy;
        }

        public String getLastIssue() {
            return lastIssue;
        }

        public LocalDateTime getLastCheck() {
            return lastCheck;
        }

        public int getConsecutiveFailures() {
            return consecutiveFailures;
        }
    }

    /**
     * Instance Health
     */
    public static class InstanceHealth {

        private final String instanceId;

        private boolean healthy = true;

        private String lastIssue;

        private LocalDateTime lastCheck =
                LocalDateTime.now();

        private int consecutiveFailures = 0;

        public InstanceHealth(
                String instanceId
        ) {

            this.instanceId = instanceId;
        }

        public void markHealthy() {

            this.healthy = true;

            this.lastIssue = null;

            this.consecutiveFailures = 0;

            this.lastCheck =
                    LocalDateTime.now();
        }

        public void markUnhealthy(
                String reason
        ) {

            this.healthy = false;

            this.lastIssue = reason;

            this.consecutiveFailures++;

            this.lastCheck =
                    LocalDateTime.now();
        }

        public boolean isHealthy() {

            return healthy &&
                    consecutiveFailures <
                            MAX_FAILED_ATTEMPTS;
        }

        public String getInstanceId() {
            return instanceId;
        }

        public boolean isHealthyStatus() {
            return healthy;
        }

        public String getLastIssue() {
            return lastIssue;
        }

        public LocalDateTime getLastCheck() {
            return lastCheck;
        }

        public int getConsecutiveFailures() {
            return consecutiveFailures;
        }
    }
}