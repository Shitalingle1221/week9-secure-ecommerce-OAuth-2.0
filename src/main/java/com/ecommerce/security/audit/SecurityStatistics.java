package com.ecommerce.security.audit;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SecurityStatistics {
    private int totalEvents;
    private Map<String, Long> eventTypeCounts;
    private Map<String, Long> userActivityCounts;
    private Map<String, Long> tenantActivityCounts;
    private long failedLoginAttempts;
    private long successfulLogins;
    private long suspiciousActivities;
    private double successRate;
    private List<String> mostActiveUsers;
    private List<String> mostActiveTenants;
    
    public long getFailedLoginAttempts() {
        return failedLoginAttempts;
    }
    
    public long getSuspiciousActivities() {
        return suspiciousActivities;
    }
    
    public long getSuccessfulLogins() {
        return successfulLogins;
    }
    
    public static class SecurityStatisticsBuilder {
        private int totalEvents;
        private Map<String, Long> eventTypeCounts;
        private Map<String, Long> userActivityCounts;
        private Map<String, Long> tenantActivityCounts;
        private long failedLoginAttempts;
        private long successfulLogins;
        private long suspiciousActivities;
        private double successRate;
        private List<String> mostActiveUsers;
        private List<String> mostActiveTenants;
        
        public SecurityStatisticsBuilder totalEvents(int totalEvents) {
            this.totalEvents = totalEvents;
            return this;
        }
        
        public SecurityStatisticsBuilder eventTypeCounts(Map<String, Long> eventTypeCounts) {
            this.eventTypeCounts = eventTypeCounts;
            return this;
        }
        
        public SecurityStatisticsBuilder userActivityCounts(Map<String, Long> userActivityCounts) {
            this.userActivityCounts = userActivityCounts;
            return this;
        }
        
        public SecurityStatisticsBuilder tenantActivityCounts(Map<String, Long> tenantActivityCounts) {
            this.tenantActivityCounts = tenantActivityCounts;
            return this;
        }
        
        public SecurityStatisticsBuilder failedLoginAttempts(long failedLoginAttempts) {
            this.failedLoginAttempts = failedLoginAttempts;
            return this;
        }
        
        public SecurityStatisticsBuilder successfulLogins(long successfulLogins) {
            this.successfulLogins = successfulLogins;
            return this;
        }
        
        public SecurityStatisticsBuilder suspiciousActivities(long suspiciousActivities) {
            this.suspiciousActivities = suspiciousActivities;
            return this;
        }
        
        public SecurityStatisticsBuilder successRate(double successRate) {
            this.successRate = successRate;
            return this;
        }
        
        public SecurityStatisticsBuilder mostActiveUsers(List<String> mostActiveUsers) {
            this.mostActiveUsers = mostActiveUsers;
            return this;
        }
        
        public SecurityStatisticsBuilder mostActiveTenants(List<String> mostActiveTenants) {
            this.mostActiveTenants = mostActiveTenants;
            return this;
        }
        
        public SecurityStatistics build() {
            SecurityStatistics stats = new SecurityStatistics();
            stats.totalEvents = this.totalEvents;
            stats.eventTypeCounts = this.eventTypeCounts;
            stats.userActivityCounts = this.userActivityCounts;
            stats.tenantActivityCounts = this.tenantActivityCounts;
            stats.failedLoginAttempts = this.failedLoginAttempts;
            stats.successfulLogins = this.successfulLogins;
            stats.suspiciousActivities = this.suspiciousActivities;
            stats.successRate = this.successRate;
            stats.mostActiveUsers = this.mostActiveUsers;
            stats.mostActiveTenants = this.mostActiveTenants;
            return stats;
        }
    }
    
    public static SecurityStatisticsBuilder builder() {
        return new SecurityStatisticsBuilder();
    }
}
