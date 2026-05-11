package com.ecommerce.security.audit;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@Component
@RequiredArgsConstructor
@Slf4j
public class SecurityEventFilter implements Filter {

    private final SecurityAuditAspect auditService;
    private static final Logger log = LoggerFactory.getLogger(SecurityEventFilter.class);

    @Override
    public void doFilter(jakarta.servlet.ServletRequest request, jakarta.servlet.ServletResponse response, 
                        FilterChain chain) throws IOException, ServletException {
        
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;
        
        try {
            // Log request start
            logRequestStart(httpRequest);
            
            // Continue with the request
            chain.doFilter(request, response);
            
        } catch (Exception e) {
            // Log security violation
            logSecurityViolation(httpRequest, e);
            throw e;
        } finally {
            // Log request completion
            logRequestCompletion(httpRequest, httpResponse);
        }
    }

    private void logRequestStart(HttpServletRequest request) {
        String clientIp = getClientIpAddress(request);
        String userAgent = request.getHeader("User-Agent");
        String uri = request.getRequestURI();
        String method = request.getMethod();
        
        log.debug("Security request started: {} {} from {} with user agent: {}", 
                method, uri, clientIp, userAgent);
    }

    private void logRequestCompletion(HttpServletRequest request, HttpServletResponse response) {
        String clientIp = getClientIpAddress(request);
        String uri = request.getRequestURI();
        int statusCode = response.getStatus();
        
        // Log suspicious status codes
        if (isSuspiciousStatusCode(statusCode)) {
            SecurityEvent event = SecurityEvent.builder()
                    .id(java.util.UUID.randomUUID().toString())
                    .eventType(SecurityEvent.EventType.SECURITY_VIOLATION)
                    .username(getUsernameFromRequest(request))
                    .tenantId(getTenantIdFromRequest(request))
                    .ipAddress(clientIp)
                    .userAgent(request.getHeader("User-Agent"))
                    .resource(uri)
                    .action("HTTP_" + request.getMethod())
                    .success(false)
                    .errorMessage("HTTP Status: " + statusCode)
                    .timestamp(java.time.LocalDateTime.now())
                    .sessionId(request.getSession(false) != null ? request.getSession().getId() : null)
                    .requestId(getRequestIdFromRequest(request))
                    .build();
            
            auditService.logSecurityEvent(event);
        }
        
        log.debug("Security request completed: {} {} - Status: {}", 
                request.getMethod(), uri, statusCode);
    }

    private void logSecurityViolation(HttpServletRequest request, Exception e) {
        String clientIp = getClientIpAddress(request);
        String uri = request.getRequestURI();
        
        SecurityEvent event = SecurityEvent.builder()
                .id(java.util.UUID.randomUUID().toString())
                .eventType(SecurityEvent.EventType.SECURITY_VIOLATION)
                .username(getUsernameFromRequest(request))
                .tenantId(getTenantIdFromRequest(request))
                .ipAddress(clientIp)
                .userAgent(request.getHeader("User-Agent"))
                .resource(uri)
                .action("SECURITY_EXCEPTION")
                .success(false)
                .errorMessage(e.getMessage())
                .timestamp(java.time.LocalDateTime.now())
                .sessionId(request.getSession(false) != null ? request.getSession().getId() : null)
                .requestId(getRequestIdFromRequest(request))
                .build();
        
        auditService.logSecurityEvent(event);
    }

    private String getClientIpAddress(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        
        String xRealIp = request.getHeader("X-Real-IP");
        if (xRealIp != null && !xRealIp.isEmpty()) {
            return xRealIp;
        }
        
        return request.getRemoteAddr();
    }

    private String getUsernameFromRequest(HttpServletRequest request) {
        // Try to get username from JWT token
        String authorization = request.getHeader("Authorization");
        if (authorization != null && authorization.startsWith("Bearer ")) {
            // In a real implementation, you would decode the JWT token
            // For now, return null
            return null;
        }
        
        // Try to get from session
        if (request.getUserPrincipal() != null) {
            return request.getUserPrincipal().getName();
        }
        
        return null;
    }

    private String getTenantIdFromRequest(HttpServletRequest request) {
        return request.getHeader("X-Tenant-ID");
    }

    private String getRequestIdFromRequest(HttpServletRequest request) {
        return request.getHeader("X-Request-ID");
    }

    private boolean isSuspiciousStatusCode(int statusCode) {
        return statusCode == 401 ||  // Unauthorized
               statusCode == 403 ||  // Forbidden
               statusCode == 404 ||  // Not Found (potential enumeration)
               statusCode == 429 ||  // Too Many Requests
               statusCode >= 500;   // Server Errors
    }

    @Override
    public void init(jakarta.servlet.FilterConfig filterConfig) throws ServletException {
        log.info("Security Event Filter initialized");
    }

    @Override
    public void destroy() {
        log.info("Security Event Filter destroyed");
    }
}
