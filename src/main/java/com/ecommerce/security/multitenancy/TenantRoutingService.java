package com.ecommerce.security.multitenancy;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import com.ecommerce.security.multitenancy.TenantHealthMonitor.InstanceHealth;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Service
@RequiredArgsConstructor
@Slf4j
public class TenantRoutingService {

    private final LoadBalancerConfig loadBalancerConfig;

    private final ObjectProvider<TenantHealthMonitor> tenantHealthMonitorProvider;

    // Global round robin counter
    private final AtomicInteger roundRobinIndex = new AtomicInteger(0);

    // Active connection counts
    private final Map<String, AtomicInteger> connectionCounters =
            new ConcurrentHashMap<>();

    /**
     * Main routing method
     */
    public String routeToInstance(String tenantId) {

        List<String> healthyInstances = getHealthyInstances();

        if (healthyInstances.isEmpty()) {

            log.error("No healthy instances available for tenant {}", tenantId);

            // fallback
            return loadBalancerConfig.getInstances().get(0);
        }

        String algorithm = loadBalancerConfig.getAlgorithm();

        String selectedInstance = switch (algorithm.toLowerCase()) {

            case "least-connections" ->
                    routeByLeastConnections(healthyInstances);

            case "ip-hash" ->
                    routeByIpHash(tenantId, healthyInstances);

            case "round-robin" ->
                    routeByRoundRobin(healthyInstances);

            default ->
                    routeByRoundRobin(healthyInstances);
        };

        incrementConnection(selectedInstance);

        log.info("Tenant {} routed to {}", tenantId, selectedInstance);

        return selectedInstance;
    }

    /**
     * Round robin routing
     */
    private String routeByRoundRobin(List<String> instances) {

        int index = Math.abs(
                roundRobinIndex.getAndIncrement()
        ) % instances.size();

        return instances.get(index);
    }

    /**
     * Least connections routing
     */
    private String routeByLeastConnections(List<String> instances) {

        return instances.stream()
                .min((i1, i2) -> {

                    int count1 = connectionCounters
                            .getOrDefault(i1, new AtomicInteger(0))
                            .get();

                    int count2 = connectionCounters
                            .getOrDefault(i2, new AtomicInteger(0))
                            .get();

                    return Integer.compare(count1, count2);

                })
                .orElse(instances.get(0));
    }

    /**
     * IP hash routing
     */
    private String routeByIpHash(
            String tenantId,
            List<String> instances
    ) {

        int hash = Math.abs(tenantId.hashCode());

        return instances.get(hash % instances.size());
    }

    /**
     * Healthy instances only
     */
    private List<String> getHealthyInstances() {

        return loadBalancerConfig.getInstances()
                .stream()
                .filter(this::isInstanceHealthy)
                .toList();
    }

    /**
     * Instance health validation
     */
    private boolean isInstanceHealthy(String instance) {

        TenantHealthMonitor monitor =
                tenantHealthMonitorProvider.getIfAvailable();

        if (monitor == null) {
            return false;
        }

        TenantHealthMonitor.InstanceHealth health =
                monitor.getInstanceHealth(instance);

        return health != null &&
               health.isHealthy();
    }

    /**
     * Increment active connection count
     */
    private void incrementConnection(String instanceId) {

        connectionCounters.putIfAbsent(
                instanceId,
                new AtomicInteger(0)
        );

        connectionCounters.get(instanceId)
                .incrementAndGet();
    }

    /**
     * Release connection
     */
    public void decrementConnection(String instanceId) {

        AtomicInteger counter = connectionCounters.get(instanceId);

        if (counter != null) {

            int value = counter.decrementAndGet();

            if (value < 0) {
                counter.set(0);
            }
        }
    }

    /**
     * Routing statistics
     */
    public Map<String, Object> getRoutingStats() {

        Map<String, Object> stats = new HashMap<>();

        stats.put("algorithm",
                loadBalancerConfig.getAlgorithm());

        stats.put("totalInstances",
                loadBalancerConfig.getInstances().size());

        stats.put("healthyInstances",
                getHealthyInstances().size());

        stats.put("connectionCounts",
                getConnectionStats());

        return stats;
    }

    /**
     * Connection stats
     */
    public Map<String, Integer> getConnectionStats() {

        return connectionCounters.entrySet()
                .stream()
                .collect(java.util.stream.Collectors.toMap(
                        Map.Entry::getKey,
                        e -> e.getValue().get()
                ));
    }

    /**
     * Reset counters
     */
    public void resetCounters() {

        connectionCounters.clear();

        roundRobinIndex.set(0);

        log.info("Routing counters reset");
    }
}