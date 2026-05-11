package com.ecommerce.security.multitenancy;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "application.instance")
public class ApplicationInstanceConfig {
    
    private String id = "default";
    private String region = "default";
    private String zone = "default";
    private boolean shared = true;
    private int maxConnections = 100;
    private int maxTenants = 10;
    private String instanceType = "shared"; // shared, dedicated, hybrid
    private boolean autoScaling = false;
    private int minInstances = 1;
    private int maxInstances = 5;
    private int scaleUpThreshold = 80; // percentage
    private int scaleDownThreshold = 30; // percentage
    
    public String getId() {
        return id;
    }
    
    public void setId(String id) {
        this.id = id;
    }
    
    public String getRegion() {
        return region;
    }
    
    public void setRegion(String region) {
        this.region = region;
    }
    
    public String getZone() {
        return zone;
    }
    
    public void setZone(String zone) {
        this.zone = zone;
    }
    
    public boolean isShared() {
        return shared;
    }
    
    public void setShared(boolean shared) {
        this.shared = shared;
    }
    
    public int getMaxConnections() {
        return maxConnections;
    }
    
    public void setMaxConnections(int maxConnections) {
        this.maxConnections = maxConnections;
    }
    
    public int getMaxTenants() {
        return maxTenants;
    }
    
    public void setMaxTenants(int maxTenants) {
        this.maxTenants = maxTenants;
    }
    
    public String getInstanceType() {
        return instanceType;
    }
    
    public void setInstanceType(String instanceType) {
        this.instanceType = instanceType;
    }
    
    public boolean isAutoScaling() {
        return autoScaling;
    }
    
    public void setAutoScaling(boolean autoScaling) {
        this.autoScaling = autoScaling;
    }
    
    public int getMinInstances() {
        return minInstances;
    }
    
    public void setMinInstances(int minInstances) {
        this.minInstances = minInstances;
    }
    
    public int getMaxInstances() {
        return maxInstances;
    }
    
    public void setMaxInstances(int maxInstances) {
        this.maxInstances = maxInstances;
    }
    
    public int getScaleUpThreshold() {
        return scaleUpThreshold;
    }
    
    public void setScaleUpThreshold(int scaleUpThreshold) {
        this.scaleUpThreshold = scaleUpThreshold;
    }
    
    public int getScaleDownThreshold() {
        return scaleDownThreshold;
    }
    
    public void setScaleDownThreshold(int scaleDownThreshold) {
        this.scaleDownThreshold = scaleDownThreshold;
    }
}
