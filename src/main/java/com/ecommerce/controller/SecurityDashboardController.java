package com.ecommerce.controller;

import com.ecommerce.security.audit.SecurityAuditService;
import com.ecommerce.security.audit.SecurityEvent;
import com.ecommerce.security.audit.SecurityEventQueryFilter;
import com.ecommerce.security.audit.SecurityStatistics;
import com.ecommerce.security.mfa.TwoFactorAuthService;
import com.ecommerce.security.multitenancy.TenantHealthMonitor;
import com.ecommerce.security.password.PasswordPolicyService;
import rate_limiting.RateLimitingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/security/dashboard")
@RequiredArgsConstructor
@Slf4j
public class SecurityDashboardController {

    private final SecurityAuditService auditService;
    private final TwoFactorAuthService twoFactorAuthService;
    private final TenantHealthMonitor tenantHealthMonitor;
    private final PasswordPolicyService passwordPolicyService;
    private final RateLimitingService rateLimitingService;
    private static final Logger log = LoggerFactory.getLogger(SecurityDashboardController.class);

    @GetMapping("/overview")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<Map<String, Object>> getSecurityOverview() {
        try {
            LocalDateTime since = LocalDateTime.now().minusDays(7); // Last 7 days
            
            Map<String, Object> overview = new HashMap<>();
            
            // Security statistics
            SecurityStatistics stats = auditService.getSecurityStatistics(since);
            overview.put("securityStatistics", stats);
            
            // System health
            Map<String, Object> systemHealth = tenantHealthMonitor.getSystemHealth();
            overview.put("systemHealth", systemHealth);
            
            // Rate limiting stats
            Map<String, Object> rateLimitStats = new HashMap<>();
            overview.put("rateLimiting", rateLimitStats);
            
            // Password policy info
            overview.put("passwordPolicy", passwordPolicyService.getPolicyConfig());
            
            // 2FA statistics
            overview.put("twoFactorAuth", getTwoFactorStatistics());
            
            // Recent security events
            List<SecurityEvent> recentEvents = auditService.getRecentEvents(10);
            overview.put("recentEvents", recentEvents);
            // Security score
            overview.put("securityScore", calculateSecurityScore(stats));
            
            return ResponseEntity.ok(overview);
            
        } catch (Exception e) {
            log.error("Error getting security overview", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/events")
    public ResponseEntity<?> getSecurityEvents(
            @RequestParam(required = false) String eventType,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String tenantId,
            @RequestParam(required = false) String start,
            @RequestParam(required = false) String end,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {

        try {

            // 1. Convert date strings safely
            LocalDateTime startDate = (start != null) ? LocalDateTime.parse(start)
                    : LocalDateTime.now().minusDays(7);

            LocalDateTime endDate = (end != null) ? LocalDateTime.parse(end)
                    : LocalDateTime.now();

            // 2. Build filter object
            SecurityEventQueryFilter filter =
                    SecurityEventQueryFilter.builder()
                            .eventType(eventType)
                            .username(username)
                            .tenantId(tenantId)
                            .startDate(startDate)
                            .endDate(endDate)
                            .build();

            // 3. Fetch data
            var events = auditService.getSecurityEvents(
                    filter,
                    org.springframework.data.domain.PageRequest.of(page, size)
            );

            // 4. Build response
            Map<String, Object> response = new HashMap<>();

            response.put("events", events.getContent());

            response.put("pagination", Map.of(
                    "page", events.getNumber(),
                    "size", events.getSize(),
                    "totalElements", events.getTotalElements(),
                    "totalPages", events.getTotalPages(),
                    "first", events.isFirst(),
                    "last", events.isLast()
            ));

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(Map.of(
                            "error", "Failed to fetch security events",
                            "message", e.getMessage()
                    ));
        }
    }
    @GetMapping("/threats")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> getSecurityThreats() {
        try {
            LocalDateTime since = LocalDateTime.now().minusDays(1); // Last 24 hours
            
            Map<String, Object> threats = new HashMap<>();
            
            // Failed login attempts
            var failedLogins = auditService.getFailedLoginAttempts(since, 50);
            threats.put("failedLoginAttempts", Map.of(
                    "count", failedLogins.size(),
                    "threshold", 10,
                    "status", failedLogins.size() >= 10 ? "HIGH" : "NORMAL",
                    "details", failedLogins
            ));
            
            // Suspicious activities
            var suspiciousActivities = auditService.getSuspiciousActivities(since);
            threats.put("suspiciousActivities", Map.of(
                    "count", suspiciousActivities.size(),
                    "threshold", 5,
                    "status", suspiciousActivities.size() >= 5 ? "HIGH" : "NORMAL",
                    "details", suspiciousActivities
            ));
            
            // Rate limit violations
            threats.put("rateLimitViolations", getRateLimitViolations());
            
            // Blocked IPs
            threats.put("blockedIps", getBlockedIps());
            
            // Overall threat level
            int threatScore = calculateThreatScore(failedLogins.size(), suspiciousActivities.size());
            String threatLevel = getThreatLevel(threatScore);
            
            threats.put("overall", Map.of(
                    "score", threatScore,
                    "level", threatLevel,
                    "status", threatScore >= 50 ? "CRITICAL" : threatScore >= 30 ? "HIGH" : threatScore >= 15 ? "MEDIUM" : "LOW"
            ));
            
            return ResponseEntity.ok(threats);
            
        } catch (Exception e) {
            log.error("Error getting security threats", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/compliance")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> getComplianceStatus() {
        try {
            Map<String, Object> compliance = new HashMap<>();
            
            // OWASP Top 10 compliance
            compliance.put("owaspTop10", getOwaspCompliance());
            
            // Password policy compliance
            compliance.put("passwordPolicy", getPasswordPolicyCompliance());
            
            // Session management compliance
            compliance.put("sessionManagement", getSessionManagementCompliance());
            
            // Access control compliance
            compliance.put("accessControl", getAccessControlCompliance());
            
            // Overall compliance score
            compliance.put("overallScore", calculateComplianceScore());
            
            return ResponseEntity.ok(compliance);
            
        } catch (Exception e) {
            log.error("Error getting compliance status", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/metrics")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<Map<String, Object>> getSecurityMetrics() {
        try {
            LocalDateTime since = LocalDateTime.now().minusDays(30); // Last 30 days
            
            Map<String, Object> metrics = new HashMap<>();
            
            // Authentication metrics
            metrics.put("authentication", getAuthenticationMetrics(since));
            
            // Authorization metrics
            metrics.put("authorization", getAuthorizationMetrics(since));
            
            // Session metrics
            metrics.put("sessions", getSessionMetrics());
            
            // Password metrics
            metrics.put("passwords", getPasswordMetrics(since));
            
            // 2FA metrics
            metrics.put("twoFactorAuth", getTwoFactorMetrics(since));
            
            // Rate limiting metrics
            metrics.put("rateLimiting", getRateLimitMetrics(since));
            
            // Audit metrics
            metrics.put("auditing", getAuditMetrics(since));
            
            return ResponseEntity.ok(metrics);
            
        } catch (Exception e) {
            log.error("Error getting security metrics", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    @PostMapping("/export")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<byte[]> exportSecurityData(
            @RequestParam String format,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        
        try {
            LocalDateTime start = startDate != null ? LocalDateTime.parse(startDate) : LocalDateTime.now().minusDays(30);
            LocalDateTime end = endDate != null ? LocalDateTime.parse(endDate) : LocalDateTime.now();
            
            com.ecommerce.security.audit.SecurityEventQueryFilter filter = 
                    com.ecommerce.security.audit.SecurityEventQueryFilter.builder()
                            .startDate(start)
                            .endDate(end)
                            .build();
            
            var events = auditService.exportSecurityEvents(filter, format);
            
            // In real implementation, you'd generate CSV/Excel/PDF based on format
            String filename = "security_export_" + format + "_" + System.currentTimeMillis() + "." + format.toLowerCase();
            
            return ResponseEntity.ok()
                    .header("Content-Disposition", "attachment; filename=\"" + filename + "\"")
                    .header("Content-Type", getContentType(format))
                    .body("Exported data would be here".getBytes());
            
        } catch (Exception e) {
            log.error("Error exporting security data", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/alerts")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<Map<String, Object>> getSecurityAlerts() {
        try {
            Map<String, Object> alerts = new HashMap<>();
            
            // Active alerts
            alerts.put("active", getActiveSecurityAlerts());
            
            // Alert history
            alerts.put("history", getSecurityAlertHistory());
            
            // Alert configuration
            alerts.put("configuration", getAlertConfiguration());
            
            return ResponseEntity.ok(alerts);
            
        } catch (Exception e) {
            log.error("Error getting security alerts", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    private Map<String, Object> getTwoFactorStatistics() {
        // In real implementation, you'd query 2FA usage statistics
        return Map.of(
                "enabled", 45, // percentage of users with 2FA enabled
                "verificationRate", 98.5, // percentage of successful verifications
                "backupCodesGenerated", 12,
                "backupCodesUsed", 8
        );
    }

    private int calculateSecurityScore(SecurityStatistics stats) {
        int score = 100; // Start with perfect score
        
        // Deduct points for failed logins
        score -= Math.min(20, stats.getFailedLoginAttempts() * 2);
        
        // Deduct points for suspicious activities
        score -= Math.min(15, stats.getSuspiciousActivities() * 3);
        
        // Add points for successful logins
        score += Math.min(10, stats.getSuccessfulLogins() / 10);
        
        return Math.max(0, Math.min(100, score));
    }

    private Map<String, Object> getRateLimitViolations() {
        // In real implementation, you'd query rate limit violations
        return Map.of(
                "total", 15,
                "byType", Map.of(
                        "login", 5,
                        "api", 8,
                        "password_reset", 2
                ),
                "byHour", Map.of(
                        "2024-05-05T10:00:00", 3,
                        "2024-05-05T11:00:00", 7,
                        "2024-05-05T12:00:00", 5
                )
        );
    }

    private Map<String, Object> getBlockedIps() {
        // In real implementation, you'd query blocked IPs
        return Map.of(
                "total", 8,
                "ips", java.util.List.of(
                        "192.168.1.100",
                        "10.0.0.15",
                        "203.0.113.5"
                ),
                "reasons", Map.of(
                        "192.168.1.100", "Brute force attempt",
                        "10.0.0.15", "SQL injection attempt",
                        "203.0.113.5", "Multiple failed logins"
                )
        );
    }

    private int calculateThreatScore(int failedLogins, int suspiciousActivities) {
        return (failedLogins * 5) + (suspiciousActivities * 10);
    }

    private String getThreatLevel(int score) {
        if (score >= 50) return "CRITICAL";
        if (score >= 30) return "HIGH";
        if (score >= 15) return "MEDIUM";
        return "LOW";
    }

    private Map<String, Object> getOwaspCompliance() {
        return Map.ofEntries(
                Map.entry("A01_Broken_Access_Control", "COMPLIANT"),
                Map.entry("A02_Cryptographic_Failures", "COMPLIANT"),
                Map.entry("A03_Injection", "COMPLIANT"),
                Map.entry("A04_Insecure_Design", "PARTIALLY_COMPLIANT"),
                Map.entry("A05_Security_Misconfiguration", "COMPLIANT"),
                Map.entry("A06_Vulnerable_Components", "COMPLIANT"),
                Map.entry("A07_Identification_Authentication_Failures", "COMPLIANT"),
                Map.entry("A08_Software_Data_Integrity_Failures", "COMPLIANT"),
                Map.entry("A09_Security_Logging_Monitoring", "COMPLIANT"),
                Map.entry("A10_Server_Side_Request_Forgery", "COMPLIANT"),
                Map.entry("overallScore", 85)
        );
    }

    private Map<String, Object> getPasswordPolicyCompliance() {
        return Map.of(
                "minimumLength", "COMPLIANT",
                "complexity", "COMPLIANT",
                "historyCheck", "COMPLIANT",
                "noCommonPasswords", "COMPLIANT",
                "overallScore", 95
        );
    }

    private Map<String, Object> getSessionManagementCompliance() {
        return Map.of(
                "secureCookies", "COMPLIANT",
                "sessionTimeout", "COMPLIANT",
                "sessionFixation", "COMPLIANT",
                "overallScore", 90
        );
    }

    private Map<String, Object> getAccessControlCompliance() {
        return Map.of(
                "roleBasedAccess", "COMPLIANT",
                "leastPrivilege", "COMPLIANT",
                "authorization", "COMPLIANT",
                "overallScore", 88
        );
    }

    private int calculateComplianceScore() {
        // Calculate overall compliance score based on various factors
        return 87; // Example score
    }

    private Map<String, Object> getAuthenticationMetrics(LocalDateTime since) {
        return Map.of(
                "totalAttempts", 1250,
                "successfulLogins", 1180,
                "failedLogins", 70,
                "successRate", 94.4,
                "uniqueUsers", 245,
                "avgResponseTime", 180
        );
    }

    private Map<String, Object> getAuthorizationMetrics(LocalDateTime since) {
        return Map.of(
                "totalAccessChecks", 5420,
                "authorizedAccess", 5180,
                "deniedAccess", 240,
                "authorizationRate", 95.6
        );
    }

    private Map<String, Object> getSessionMetrics() {
        return Map.of(
                "activeSessions", 145,
                "maxSessions", 200,
                "avgSessionDuration", 1800,
                "expiredSessions", 25
        );
    }

    private Map<String, Object> getPasswordMetrics(LocalDateTime since) {
        return Map.of(
                "passwordChanges", 85,
                "passwordResets", 42,
                "failedAttempts", 15,
                "policyViolations", 3
        );
    }

    private Map<String, Object> getTwoFactorMetrics(LocalDateTime since) {
        return Map.of(
                "twoFactorEnabled", 110,
                "twoFactorDisabled", 135,
                "verificationAttempts", 245,
                "backupCodesGenerated", 18,
                "verificationRate", 96.3
        );
    }

    private Map<String, Object> getRateLimitMetrics(LocalDateTime since) {
        return Map.of(
                "totalRateLimitHits", 156,
                "rateLimitViolations", 23,
                "blockedRequests", 45,
                "topLimitedEndpoints", java.util.List.of("/api/auth/login", "/api/products")
        );
    }

    private Map<String, Object> getAuditMetrics(LocalDateTime since) {
        return Map.of(
                "totalEvents", 2840,
                "securityEvents", 156,
                "suspiciousEvents", 12,
                "auditLogSize", "2.4GB",
                "retentionDays", 90
        );
    }

    private Map<String, Object> getActiveSecurityAlerts() {
        return Map.of(
                "critical", 2,
                "high", 5,
                "medium", 8,
                "low", 12,
                "total", 27
        );
    }

    private Map<String, Object> getSecurityAlertHistory() {
        return Map.of(
                "last24Hours", 15,
                "last7Days", 89,
                "last30Days", 342,
                "resolved", 298,
                "unresolved", 44
        );
    }

    private Map<String, Object> getAlertConfiguration() {
        return Map.of(
                "emailNotifications", true,
                "smsNotifications", true,
                "webhookNotifications", true,
                "severityThresholds", Map.of(
                        "critical", 1,
                        "high", 5,
                        "medium", 10,
                        "low", 20
                )
        );
    }

    private String getContentType(String format) {
        return switch (format.toLowerCase()) {
            case "csv" -> "text/csv";
            case "json" -> "application/json";
            case "pdf" -> "application/pdf";
            case "excel" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            default -> "application/octet-stream";
        };
    }
}
