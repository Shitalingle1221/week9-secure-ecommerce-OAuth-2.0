package com.ecommerce.security.multitenancy;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

@Component
@Slf4j
public class TenantFilter extends OncePerRequestFilter {

    private static final String TENANT_HEADER = "X-Tenant-ID";
    private static final String DEFAULT_TENANT = "default";
    private static final Logger log = LoggerFactory.getLogger(TenantFilter.class);

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, 
                                  FilterChain filterChain) throws ServletException, IOException {
        String tenantId = extractTenantId(request);
        
        if (tenantId != null) {
            TenantContext.setCurrentTenant(tenantId);
            log.debug("Set tenant context: {}", tenantId);
        } else {
            TenantContext.setCurrentTenant(DEFAULT_TENANT);
            log.debug("Set default tenant context");
        }

        try {
            filterChain.doFilter(request, response);
        } finally {
            TenantContext.clear();
            log.debug("Cleared tenant context");
        }
    }

    private String extractTenantId(HttpServletRequest request) {
        // Try to get tenant from header first
        String tenantId = request.getHeader(TENANT_HEADER);
        
        if (tenantId != null && !tenantId.trim().isEmpty()) {
            return tenantId.trim();
        }

        // Try to get tenant from subdomain
        String host = request.getServerName();
        if (host != null && !host.equals("localhost") && !host.equals("127.0.0.1")) {
            String[] parts = host.split("\\.");
            if (parts.length > 2) {
                return parts[0]; // First subdomain is tenant ID
            }
        }

        return null;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path.startsWith("/actuator/") || 
               path.startsWith("/health") ||
               path.startsWith("/info");
    }
}
