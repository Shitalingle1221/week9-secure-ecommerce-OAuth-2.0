package com.ecommerce.security.audit;

import com.ecommerce.security.multitenancy.TenantContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.UUID;

@Aspect
@Component
@RequiredArgsConstructor
@Slf4j
public class SecurityAuditAspect {

    private final HttpServletRequest request;
    private static final Logger log = LoggerFactory.getLogger(SecurityAuditAspect.class);

    @Around("@annotation(auditable)")
    public Object auditMethod(ProceedingJoinPoint joinPoint, Auditable auditable) throws Throwable {

        SecurityEvent baseEvent = createBaseEvent(auditable.eventType());

        try {
            Object result = joinPoint.proceed();

            SecurityEvent successEvent = baseEvent.toBuilder()
                    .success(true)
                    .build();

            logSecurityEvent(successEvent);
            return result;

        } catch (Exception e) {

            SecurityEvent failureEvent = baseEvent.toBuilder()
                    .success(false)
                    .errorMessage(safeError(e))
                    .build();

            logSecurityEvent(failureEvent);
            throw e;
        }
    }

    private SecurityEvent createBaseEvent(SecurityEvent.EventType eventType) {

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        return SecurityEvent.builder()
                .id(UUID.randomUUID().toString())
                .eventType(eventType)
                .username(authentication != null ? authentication.getName() : "anonymous")
                .tenantId(TenantContext.getCurrentTenant())
                .ipAddress(getClientIpAddress())
                .userAgent(request.getHeader("User-Agent"))
                .timestamp(LocalDateTime.now())
                .sessionId(request.getSession(false) != null
                        ? request.getSession().getId()
                        : null)
                .requestId(UUID.randomUUID().toString())
                .success(false) // default
                .build();
    }

    private String getClientIpAddress() {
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

    private String safeError(Exception e) {
        // Prevent leaking internal stack details
        return e.getClass().getSimpleName();
    }

    void logSecurityEvent(SecurityEvent event) {
        if (event.isSuccess()) {
            log.info("SECURITY EVENT SUCCESS | {} | user={} | ip={} | tenant={}",
                    event.getEventType(),
                    event.getUsername(),
                    event.getIpAddress(),
                    event.getTenantId());
        } else {
            log.warn("SECURITY EVENT FAILED | {} | user={} | ip={} | error={}",
                    event.getEventType(),
                    event.getUsername(),
                    event.getIpAddress(),
                    event.getErrorMessage());
        }
    }
}