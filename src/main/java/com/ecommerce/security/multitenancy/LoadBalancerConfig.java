package com.ecommerce.security.multitenancy;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Configuration
@ConfigurationProperties(prefix = "load-balancer")
public class LoadBalancerConfig {
    
    private boolean enabled = true;
    private String algorithm = "round-robin"; // round-robin, least-connections, ip-hash
    private List<String> instances = List.of("localhost:8080", "localhost:8081", "localhost:8082");
    private Map<String, String> tenantRouting = new HashMap<>(Map.of(
        "tenant1", "localhost:8080",
        "tenant2", "localhost:8081", 
        "tenant3", "localhost:8082"
    ));
    private int healthCheckInterval = 30; // seconds
    private int maxRetries = 3;
    private int timeout = 5000; // milliseconds
    
    public boolean isEnabled() {
        return enabled;
    }
    
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
    
    public String getAlgorithm() {
        return algorithm;
    }
    
    public void setAlgorithm(String algorithm) {
        this.algorithm = algorithm;
    }
    
    public List<String> getInstances() {
        return instances;
    }
    
    public void setInstances(List<String> instances) {
        this.instances = instances;
    }
    
    public Map<String, String> getTenantRouting() {
        return tenantRouting;
    }
    
    public void setTenantRouting(Map<String, String> tenantRouting) {
        this.tenantRouting = tenantRouting;
    }
    
    public int getHealthCheckInterval() {
        return healthCheckInterval;
    }
    
    public void setHealthCheckInterval(int healthCheckInterval) {
        this.healthCheckInterval = healthCheckInterval;
    }
    
    public int getMaxRetries() {
        return maxRetries;
    }
    
    public void setMaxRetries(int maxRetries) {
        this.maxRetries = maxRetries;
    }
    
    public int getTimeout() {
        return timeout;
    }
    
    public void setTimeout(int timeout) {
        this.timeout = timeout;
    }
}
