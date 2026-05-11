package com.ecommerce.controller;

import com.ecommerce.security.multitenancy.TenantHealthMonitor;
import com.ecommerce.security.multitenancy.TenantRoutingService;
import com.ecommerce.security.multitenancy.TenantAwareConnectionPool;
import com.ecommerce.security.multitenancy.MultiTenantDataSourceRouter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

@RestController
@RequestMapping("/api/tenant-health")
@RequiredArgsConstructor
@Slf4j
public class TenantHealthController {

    private final TenantHealthMonitor healthMonitor;
    private static final Logger log = LoggerFactory.getLogger(TenantHealthController.class);
    private final TenantRoutingService routingService;
    private final TenantAwareConnectionPool connectionPool;
    private final MultiTenantDataSourceRouter dataSourceRouter;

    @GetMapping("/system")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> getSystemHealth() {
        Map<String, Object> health = healthMonitor.getSystemHealth();
        return ResponseEntity.ok(health);
    }

    @GetMapping("/summary")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<Map<String, Object>> getHealthSummary() {
        Map<String, Object> summary = healthMonitor.getHealthSummary();
        return ResponseEntity.ok(summary);
    }

    @GetMapping("/instances")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> getInstanceHealth() {
        Map<String, Object> health = Map.of(
            "routingStats", routingService.getRoutingStats(),
            "connectionStats", connectionPool.getConnectionStatistics(),
            "dataSourceStats", dataSourceRouter.getRoutingStatistics()
        );
        return ResponseEntity.ok(health);
    }

    @GetMapping("/instances/{instanceId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Object> getInstanceHealth(@PathVariable String instanceId) {
        var health = healthMonitor.getInstanceHealth(instanceId);
        return ResponseEntity.ok(health);
    }

    @GetMapping("/tenants")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<Map<String, Object>> getTenantHealth() {
        Map<String, Object> health = Map.of(
            "connectionPoolHealth", connectionPool.healthCheck(),
            "dataSourceHealth", dataSourceRouter.healthCheck(),
            "routingStats", routingService.getRoutingStats()
        );
        return ResponseEntity.ok(health);
    }

    @GetMapping("/tenants/{tenantId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<Object> getTenantHealth(@PathVariable String tenantId) {
        var health = healthMonitor.getTenantHealth(tenantId);
        return ResponseEntity.ok(health);
    }

    @PostMapping("/reset")
    public ResponseEntity<Map<String, String>> resetHealthMonitoring(
            @RequestParam String tenantId) {

        healthMonitor.resetHealthMonitoring();
        routingService.resetCounters();
        connectionPool.resetStatistics();

        log.info("Health monitoring reset by admin for tenant: {}", tenantId);

        return ResponseEntity.ok(Map.of("message", "Reset successful"));
    }

    @GetMapping("/routing")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> getRoutingStatistics() {
        Map<String, Object> stats = routingService.getRoutingStats();
        return ResponseEntity.ok(stats);
    }

    @GetMapping("/connections")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<Map<String, Object>> getConnectionStatistics() {
        Map<String, Object> stats = connectionPool.getConnectionStatistics();
        return ResponseEntity.ok(stats);
    }

    @GetMapping("/data-sources")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> getDataSourceStatistics() {
        Map<String, Object> stats = dataSourceRouter.getRoutingStatistics();
        return ResponseEntity.ok(stats);
    }

    @GetMapping("/dashboard")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<Map<String, Object>> getDashboardData() {
        Map<String, Object> dashboard = Map.of(
            "systemHealth", healthMonitor.getHealthSummary(),
            "routingStats", routingService.getRoutingStats(),
            "connectionStats", connectionPool.getConnectionStatistics(),
            "dataSourceStats", dataSourceRouter.getRoutingStatistics()
        );
        
        return ResponseEntity.ok(dashboard);
    }

    @GetMapping("/topology")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> getSystemTopology() {
        Map<String, Object> topology = Map.of(
            "loadBalancer", Map.of(
                "enabled", true,
                "algorithm", "round-robin",
                "instances", 3
            ),
            "tenantResolution", Map.of(
                "methods", Map.of(
                    "header", "X-Tenant-ID",
                    "subdomain", "tenant.example.com",
                    "path", "/api/tenant/{tenantId}"
                )
            ),
            "dataSources", Map.of(
                "shared", "ecommerce_shared",
                "tenants", Map.of(
                    "tenant1", "ecommerce_tenant1",
                    "tenant2", "ecommerce_tenant2",
                    "tenant3", "ecommerce_tenant3"
                )
            ),
            "healthMonitoring", Map.of(
                "interval", "30 seconds",
                "timeout", "5 seconds",
                "maxFailures", 3
            )
        );
        
        return ResponseEntity.ok(topology);
    }
}
