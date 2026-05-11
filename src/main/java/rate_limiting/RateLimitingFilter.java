package rate_limiting;

import com.ecommerce.security.multitenancy.TenantContext;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class RateLimitingFilter extends OncePerRequestFilter {

    private final RateLimitingService rateLimitingService;
    private static final Logger log = LoggerFactory.getLogger(RateLimitingFilter.class);
    private final ObjectMapper objectMapper;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, 
                                      FilterChain filterChain) throws ServletException, IOException {
        
        String path = request.getRequestURI();
        String method = request.getMethod();
        String clientIp = getClientIpAddress(request);
        String userAgent = request.getHeader("User-Agent");
        
        try {
            // Skip rate limiting for health checks and static resources
            if (shouldSkipRateLimiting(path)) {
                filterChain.doFilter(request, response);
                return;
            }
            
            // Determine rate limiting type and key
            RateLimitingService.RateLimitType type = determineRateLimitType(path);
            String rateLimitKey = buildRateLimitKey(request, type);
            
            // Check rate limit
            if (!rateLimitingService.isAllowed(rateLimitKey, type)) {
                handleRateLimitExceeded(response, rateLimitKey, type);
                return;
            }
            
            // Add rate limit headers
            addRateLimitHeaders(response, rateLimitKey, type);
            
            filterChain.doFilter(request, response);
            
        } catch (Exception e) {
            log.error("Error in rate limiting filter", e);
            filterChain.doFilter(request, response);
        }
    }

    private boolean shouldSkipRateLimiting(String path) {
        return path.startsWith("/actuator/health") ||
               path.startsWith("/actuator/info") ||
               path.startsWith("/static/") ||
               path.endsWith(".css") ||
               path.endsWith(".js") ||
               path.endsWith(".png") ||
               path.endsWith(".jpg") ||
               path.endsWith(".gif");
    }

    private RateLimitingService.RateLimitType determineRateLimitType(String path) {
        if (path.startsWith("/api/auth/login")) {
            return RateLimitingService.RateLimitType.LOGIN;
        } else if (path.startsWith("/api/auth/password-reset")) {
            return RateLimitingService.RateLimitType.PASSWORD_RESET;
        } else if (path.startsWith("/oauth2/")) {
            return RateLimitingService.RateLimitType.OAUTH2;
        } else if (path.startsWith("/api/upload")) {
            return RateLimitingService.RateLimitType.UPLOAD;
        } else if (path.startsWith("/api/export")) {
            return RateLimitingService.RateLimitType.EXPORT;
        } else {
            return RateLimitingService.RateLimitType.API;
        }
    }

    private String buildRateLimitKey(HttpServletRequest request, RateLimitingService.RateLimitType type) {
        String clientIp = getClientIpAddress(request);
        String tenantId = TenantContext.getCurrentTenant();
        String path = request.getRequestURI();
        
        // For authenticated requests, use user ID if available
        String userId = getUserIdFromRequest(request);
        
        return switch (type) {
            case LOGIN -> String.format("login:%s", clientIp);
            case PASSWORD_RESET -> String.format("password_reset:%s", clientIp);
            case OAUTH2 -> String.format("oauth2:%s", clientIp);
            case API -> {
                if (userId != null) {
                    yield String.format("api:user:%s:%s", userId, path);
                } else if (tenantId != null) {
                    yield String.format("api:tenant:%s:%s", tenantId, path);
                } else {
                    yield String.format("api:ip:%s:%s", clientIp, path);
                }
            }
            case UPLOAD -> {
                if (userId != null) {
                    yield String.format("upload:user:%s", userId);
                } else {
                    yield String.format("upload:ip:%s", clientIp);
                }
            }
            case EXPORT -> {
                if (userId != null) {
                    yield String.format("export:user:%s", userId);
                } else {
                    yield String.format("export:ip:%s", clientIp);
                }
            }
        };
    }

    private String getUserIdFromRequest(HttpServletRequest request) {
        // Try to get user ID from JWT token
        String authorization = request.getHeader("Authorization");
        if (authorization != null && authorization.startsWith("Bearer ")) {
            // In a real implementation, you would decode the JWT token
            // For now, we'll return null and use IP-based limiting
            return null;
        }
        return null;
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

    private void handleRateLimitExceeded(HttpServletResponse response, String key, 
                                        RateLimitingService.RateLimitType type) throws IOException {
        RateLimitStatus status = rateLimitingService.getStatus(key, type);
        
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        
        Map<String, Object> errorResponse = new HashMap<>();
        errorResponse.put("error", "RATE_LIMIT_EXCEEDED");
        errorResponse.put("message", getRateLimitMessage(type));
        errorResponse.put("type", type.name().toLowerCase());
        errorResponse.put("limit", status.getLimit());
        errorResponse.put("resetTime", status.getResetTime());
        
        String jsonResponse = objectMapper.writeValueAsString(errorResponse);
        response.getWriter().write(jsonResponse);
        
        log.warn("Rate limit exceeded for key: {} of type: {}", key, type);
    }

    private void addRateLimitHeaders(HttpServletResponse response, String key, 
                                   RateLimitingService.RateLimitType type) {
        RateLimitStatus status = rateLimitingService.getStatus(key, type);
        
        response.setHeader("X-RateLimit-Limit", String.valueOf(status.getLimit()));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(status.getRemaining()));
        response.setHeader("X-RateLimit-Reset", String.valueOf(status.getResetTime()));
        response.setHeader("X-RateLimit-Type", type.name().toLowerCase());
    }

    private String getRateLimitMessage(RateLimitingService.RateLimitType type) {
        return switch (type) {
            case LOGIN -> "Too many login attempts. Please try again later.";
            case PASSWORD_RESET -> "Too many password reset requests. Please try again later.";
            case OAUTH2 -> "Too many OAuth2 authentication attempts. Please try again later.";
            case API -> "API rate limit exceeded. Please slow down your requests.";
            case UPLOAD -> "Upload rate limit exceeded. Please wait before uploading again.";
            case EXPORT -> "Export rate limit exceeded. Please wait before exporting again.";
        };
    }
}
