package com.ecommerce.security.audit;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Getter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class SecurityEvent {

    private String id;
    private EventType eventType;
    private String username;
    private String tenantId;
    private String ipAddress;
    private String userAgent;
    private String resource;
    private String action;
    private boolean success;
    private String errorMessage;
    private LocalDateTime timestamp;
    private String sessionId;
    private String requestId;
    
    public boolean isSuccess() {
        return success;
    }
    
    public EventType getEventType() {
        return eventType;
    }
    
    public String getUsername() {
        return username;
    }
    
    public String getIpAddress() {
        return ipAddress;
    }
    
    public String getTenantId() {
        return tenantId;
    }
    
    public String getResource() {
        return resource;
    }
    
    public String getAction() {
        return action;
    }
    
    public LocalDateTime getTimestamp() {
        return timestamp;
    }
    
    public String getErrorMessage() {
        return errorMessage;
    }
    
    public SecurityEventBuilder toBuilder() {
        SecurityEventBuilder builder = new SecurityEventBuilder();
        builder.id = this.id;
        builder.eventType = this.eventType;
        builder.username = this.username;
        builder.tenantId = this.tenantId;
        builder.ipAddress = this.ipAddress;
        builder.userAgent = this.userAgent;
        builder.resource = this.resource;
        builder.action = this.action;
        builder.success = this.success;
        builder.errorMessage = this.errorMessage;
        builder.timestamp = this.timestamp;
        builder.sessionId = this.sessionId;
        builder.requestId = this.requestId;
        return builder;
    }
    
    public static class SecurityEventBuilder {
        private String id;
        private EventType eventType;
        private String username;
        private String tenantId;
        private String ipAddress;
        private String userAgent;
        private String resource;
        private String action;
        private boolean success;
        private String errorMessage;
        private LocalDateTime timestamp;
        private String sessionId;
        private String requestId;
        
        public SecurityEventBuilder id(String id) {
            this.id = id;
            return this;
        }
        
        public SecurityEventBuilder eventType(EventType eventType) {
            this.eventType = eventType;
            return this;
        }
        
        public SecurityEventBuilder username(String username) {
            this.username = username;
            return this;
        }
        
        public SecurityEventBuilder tenantId(String tenantId) {
            this.tenantId = tenantId;
            return this;
        }
        
        public SecurityEventBuilder ipAddress(String ipAddress) {
            this.ipAddress = ipAddress;
            return this;
        }
        
        public SecurityEventBuilder userAgent(String userAgent) {
            this.userAgent = userAgent;
            return this;
        }
        
        public SecurityEventBuilder resource(String resource) {
            this.resource = resource;
            return this;
        }
        
        public SecurityEventBuilder action(String action) {
            this.action = action;
            return this;
        }
        
        public SecurityEventBuilder success(boolean success) {
            this.success = success;
            return this;
        }
        
        public SecurityEventBuilder errorMessage(String errorMessage) {
            this.errorMessage = errorMessage;
            return this;
        }
        
        public SecurityEventBuilder timestamp(LocalDateTime timestamp) {
            this.timestamp = timestamp;
            return this;
        }
        
        public SecurityEventBuilder sessionId(String sessionId) {
            this.sessionId = sessionId;
            return this;
        }
        
        public SecurityEventBuilder requestId(String requestId) {
            this.requestId = requestId;
            return this;
        }
        
        public SecurityEvent build() {
            SecurityEvent event = new SecurityEvent();
            event.id = this.id;
            event.eventType = this.eventType;
            event.username = this.username;
            event.tenantId = this.tenantId;
            event.ipAddress = this.ipAddress;
            event.userAgent = this.userAgent;
            event.resource = this.resource;
            event.action = this.action;
            event.success = this.success;
            event.errorMessage = this.errorMessage;
            event.timestamp = this.timestamp;
            event.sessionId = this.sessionId;
            event.requestId = this.requestId;
            return event;
        }
    }
    
    public static SecurityEventBuilder builder() {
        return new SecurityEventBuilder();
    }

    public enum EventType {
        LOGIN_SUCCESS,
        LOGIN_FAILURE,
        LOGOUT,
        PASSWORD_CHANGE,
        PASSWORD_RESET,
        ACCOUNT_LOCKED,
        ACCOUNT_UNLOCKED,
        ROLE_ASSIGNMENT,
        ROLE_REMOVAL,
        PERMISSION_GRANTED,
        PERMISSION_REVOKED,
        DATA_ACCESS,
        DATA_MODIFICATION,
        SECURITY_VIOLATION,
        TOKEN_GENERATED,
        TOKEN_REFRESHED,
        TOKEN_BLACKLISTED,
        OAUTH2_LOGIN_SUCCESS,
        OAUTH2_LOGIN_FAILURE,
        MULTITENANT_ACCESS,
        SUSPICIOUS_ACTIVITY,
        USER_DELETE,
        TENANT_CREATE,
        TENANT_READ,
        TENANT_WRITE,
        TENANT_DELETE,
        TENANT_UPDATE,
        BACKUP_CREATE,
        BACKUP_RESTORE
    }
}