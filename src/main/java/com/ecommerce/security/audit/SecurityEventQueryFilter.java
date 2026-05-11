package com.ecommerce.security.audit;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SecurityEventQueryFilter {

    private String eventType;
    private String username;
    private String tenantId;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    
    public static class SecurityEventQueryFilterBuilder {
        private String eventType;
        private String username;
        private String tenantId;
        private LocalDateTime startDate;
        private LocalDateTime endDate;
        
        public SecurityEventQueryFilterBuilder eventType(String eventType) {
            this.eventType = eventType;
            return this;
        }
        
        public SecurityEventQueryFilterBuilder username(String username) {
            this.username = username;
            return this;
        }
        
        public SecurityEventQueryFilterBuilder tenantId(String tenantId) {
            this.tenantId = tenantId;
            return this;
        }
        
        public SecurityEventQueryFilterBuilder startDate(LocalDateTime startDate) {
            this.startDate = startDate;
            return this;
        }
        
        public SecurityEventQueryFilterBuilder endDate(LocalDateTime endDate) {
            this.endDate = endDate;
            return this;
        }
        
        public SecurityEventQueryFilter build() {
            SecurityEventQueryFilter filter = new SecurityEventQueryFilter();
            filter.eventType = this.eventType;
            filter.username = this.username;
            filter.tenantId = this.tenantId;
            filter.startDate = this.startDate;
            filter.endDate = this.endDate;
            return filter;
        }
    }
    
    public static SecurityEventQueryFilterBuilder builder() {
        return new SecurityEventQueryFilterBuilder();
    }
}