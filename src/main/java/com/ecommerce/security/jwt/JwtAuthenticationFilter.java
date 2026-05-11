package com.ecommerce.security.jwt;

import com.ecommerce.security.config.JwtConfig;
import com.ecommerce.security.multitenancy.TenantContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

@Component
@RequiredArgsConstructor
@Slf4j
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider tokenProvider;
    private final UserDetailsService userDetailsService;
    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);
    private final JwtConfig jwtConfig;
    private final TokenBlacklistService tokenBlacklistService;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                   HttpServletResponse response,
                                   FilterChain filterChain)
            throws ServletException, IOException {

        try {
            // 🔹 Extract JWT from request
            String jwt = getJwtFromRequest(request);

            if (StringUtils.hasText(jwt)) {

                // 🔹 Check blacklist first
                if (tokenBlacklistService.isBlacklisted(jwt)) {
                    log.warn("Blocked request with blacklisted token");
                }

                // 🔹 Validate token
                else if (tokenProvider.validateToken(jwt)) {

                    String username = tokenProvider.extractUsername(jwt);

                    // 🔹 Load user
                    UserDetails userDetails =
                            userDetailsService.loadUserByUsername(username);

                    // 🔹 Create authentication
                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(
                                    userDetails,
                                    null,
                                    userDetails.getAuthorities()
                            );

                    authentication.setDetails(
                            new WebAuthenticationDetailsSource()
                                    .buildDetails(request)
                    );

                    // 🔹 Set authentication
                    SecurityContextHolder.getContext()
                            .setAuthentication(authentication);

                    // 🔹 Extract tenant from token
                    String tenantId = tokenProvider.extractClaim(
                            jwt,
                            claims -> claims.get("tenantId", String.class)
                    );

                    if (tenantId != null) {
                        TenantContext.setCurrentTenant(tenantId);
                        log.debug("Tenant set: {}", tenantId);
                    }

                    log.debug("Authenticated user: {}", username);
                }
            }

            // 🔹 Continue filter chain
            filterChain.doFilter(request, response);

        } catch (Exception ex) {
            log.error("JWT Authentication failed", ex);
        } finally {
            // ✅ CRITICAL: Always clear tenant context
            TenantContext.clear();
        }
    }

    // 🔹 Extract token from header
    private String getJwtFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader(jwtConfig.getHeader());

        if (StringUtils.hasText(bearerToken)
                && bearerToken.startsWith(jwtConfig.getPrefix())) {

            return bearerToken.substring(jwtConfig.getPrefix().length());
        }

        return null;
    }
}