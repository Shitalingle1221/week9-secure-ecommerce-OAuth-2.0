package com.ecommerce.controller;

import com.ecommerce.model.dto.JwtResponse;
import com.ecommerce.model.dto.LoginRequest;
import com.ecommerce.security.audit.Auditable;
import com.ecommerce.security.audit.SecurityEvent;
import com.ecommerce.security.jwt.JwtTokenProvider;
import com.ecommerce.security.jwt.TokenBlacklistService;
import com.ecommerce.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Date;
import java.util.Map;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Slf4j
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider tokenProvider;
    private final UserService userService;
    private final TokenBlacklistService tokenBlacklistService;
    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    // ================= LOGIN =================

    @PostMapping("/login")
    @Auditable(eventType = SecurityEvent.EventType.LOGIN_SUCCESS)
    public ResponseEntity<JwtResponse> login(@Valid @RequestBody LoginRequest request,
                                            HttpServletRequest httpRequest) {

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail(),
                        request.getPassword()
                )
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);

        String accessToken = tokenProvider.generateToken(authentication);
        String refreshToken = tokenProvider.generateRefreshToken(request.getEmail());

        // ✅ Store refresh token in Redis
        tokenBlacklistService.storeRefreshToken(request.getEmail(), refreshToken);

        log.info("User logged in: {}", request.getEmail());

        return ResponseEntity.ok(
                JwtResponse.of(
                        accessToken,
                        refreshToken,
                        authentication.getName(),
                        request.getEmail(),
                        request.getTenantId(),
                        authentication.getAuthorities().stream()
                                .map(a -> a.getAuthority())
                                .toArray(String[]::new),
                        tokenProvider.getExpirationMs()
                )
        );
    }

    // ================= REFRESH =================

    @PostMapping("/refresh")
    public ResponseEntity<?> refresh(@RequestBody Map<String, String> body) {

        String refreshToken = body.get("refreshToken");

        // ❌ Validate refresh token properly
        if (refreshToken == null ||
                !tokenProvider.validateToken(refreshToken) ||
                !tokenProvider.isRefreshToken(refreshToken)) {

            return ResponseEntity.badRequest().body("Invalid refresh token");
        }

        String email = tokenProvider.extractUsername(refreshToken);

        // ❌ Check Redis (important)
        if (!tokenBlacklistService.isRefreshTokenValid(email, refreshToken)) {
            return ResponseEntity.badRequest().body("Refresh token revoked");
        }

        // ✅ Load user
        UserDetails userDetails = userService.loadUserByUsername(email);

        // ✅ Generate new tokens
        String newAccessToken = tokenProvider.generateToken(userDetails);
        String newRefreshToken = tokenProvider.generateRefreshToken(email);

        // ✅ Store rotated refresh token
        tokenBlacklistService.storeRefreshToken(email, newRefreshToken);

        log.info("Token refreshed for user: {}", email);

        return ResponseEntity.ok(Map.of(
                "token", newAccessToken,
                "refreshToken", newRefreshToken,
                "type", "Bearer",
                "expiresIn", tokenProvider.getExpirationMs()
        ));
    }

    // ================= LOGOUT =================

    @PostMapping("/logout")
    @Auditable(eventType = SecurityEvent.EventType.LOGOUT)
    public ResponseEntity<Map<String, String>> logout(HttpServletRequest request) {

        String token = extractToken(request);

        if (token != null && tokenProvider.validateToken(token)) {

            Date expiry = tokenProvider.extractExpiration(token);

            // ✅ Blacklist access token
            tokenBlacklistService.blacklistToken(token, expiry);

            String email = tokenProvider.extractUsername(token);

            // ✅ Remove refresh token from Redis
            tokenBlacklistService.removeRefreshToken(email);

            log.info("User logged out: {}", email);
        }

        SecurityContextHolder.clearContext();

        return ResponseEntity.ok(Map.of("message", "Logged out successfully"));
    }

    // ================= VALIDATE =================

    @GetMapping("/validate")
    public ResponseEntity<Map<String, Object>> validate(HttpServletRequest request) {

        String token = extractToken(request);

        if (token == null ||
                !tokenProvider.validateToken(token) ||
                tokenBlacklistService.isBlacklisted(token)) {

            return ResponseEntity.badRequest().body(Map.of("valid", false));
        }

        return ResponseEntity.ok(Map.of(
                "valid", true,
                "user", tokenProvider.extractUsername(token)
        ));
    }

    // ================= HELPER =================

    private String extractToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");

        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7);
        }

        return null;
    }
}