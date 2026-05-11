package com.ecommerce.security.multitenancy;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class TenantResolutionFilter implements Filter {

    private final LoadBalancerConfig loadBalancerConfig;
    private final TenantRoutingService tenantRoutingService;
    private static final Logger log = LoggerFactory.getLogger(TenantResolutionFilter.class);
    
    private static final String TENANT_HEADER = "X-Tenant-ID";
    private static final String SUBDOMAIN_HEADER = "X-Subdomain";
    private static final String INSTANCE_HEADER = "X-Instance-ID";
    
    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        log.info("Tenant Resolution Filter initialized");
    }
    
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        
        try {
            String tenantId = resolveTenant(httpRequest);
            String instanceId = resolveInstance(httpRequest, tenantId);
            
            if (tenantId != null) {
                TenantContext.setCurrentTenant(tenantId);
                TenantContext.setCurrentInstance(instanceId);
                
                // Set response headers for debugging
                if (response instanceof jakarta.servlet.http.HttpServletResponse httpResponse) {
                    httpResponse.setHeader("X-Tenant-ID", tenantId);
                    httpResponse.setHeader("X-Instance-ID", instanceId);
                }
                
                log.debug("Resolved tenant: {} for instance: {}", tenantId, instanceId);
            } else {
                log.debug("No tenant resolved, using default");
                TenantContext.setCurrentTenant("default");
            }
            
            chain.doFilter(request, response);
            
        } finally {
            TenantContext.clear();
        }
    }
    
    private String resolveTenant(HttpServletRequest request) {
        // Priority order: Header > Subdomain > Path Parameter > Default
        
        // 1. Check for tenant header
        String tenantHeader = request.getHeader(TENANT_HEADER);
        if (tenantHeader != null && !tenantHeader.trim().isEmpty()) {
            log.debug("Tenant resolved from header: {}", tenantHeader);
            return tenantHeader.trim();
        }
        
        // 2. Check for subdomain
        String subdomain = extractSubdomain(request);
        if (subdomain != null && isValidTenant(subdomain)) {
            log.debug("Tenant resolved from subdomain: {}", subdomain);
            return subdomain;
        }
        
        // 3. Check for path parameter
        String pathTenant = extractFromPath(request);
        if (pathTenant != null && isValidTenant(pathTenant)) {
            log.debug("Tenant resolved from path: {}", pathTenant);
            return pathTenant;
        }
        
        return null;
    }
    
    private String resolveInstance(HttpServletRequest request, String tenantId) {
        // Check for instance header
        String instanceHeader = request.getHeader(INSTANCE_HEADER);
        if (instanceHeader != null && !instanceHeader.trim().isEmpty()) {
            return instanceHeader.trim();
        }
        
        // Route based on tenant if load balancer is enabled
        if (loadBalancerConfig.isEnabled() && tenantId != null) {
            String routedInstance = tenantRoutingService.routeToInstance(tenantId);
            if (routedInstance != null) {
                return routedInstance;
            }
        }
        
        // Default instance
        return loadBalancerConfig.getInstances().get(0);
    }
    
    private String extractSubdomain(HttpServletRequest request) {
        String host = request.getServerName();
        if (host == null || host.equals("localhost") || host.equals("127.0.0.1")) {
            return null;
        }
        
        String[] parts = host.split("\\.");
        if (parts.length > 2) {
            return parts[0].toLowerCase();
        }
        
        return null;
    }
    
    private String extractFromPath(HttpServletRequest request) {
        String path = request.getRequestURI();
        if (path.startsWith("/api/tenant/")) {
            String[] pathParts = path.split("/");
            if (pathParts.length > 3) {
                return pathParts[3];
            }
        }
        return null;
    }
    
    private boolean isValidTenant(String tenantId) {
        return loadBalancerConfig.getTenantRouting().containsKey(tenantId) ||
               tenantId.equals("default") ||
               tenantId.equals("shared");
    }
    
    @Override
    public void destroy() {
        log.info("Tenant Resolution Filter destroyed");
    }
}
