package com.ecommerce.security;

import com.ecommerce.security.config.JwtConfig;
import com.ecommerce.security.jwt.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JwtTokenTest {

    private JwtTokenProvider tokenProvider;
    private UserDetails userDetails;
    private JwtConfig jwtConfig;

    @BeforeEach
    void setUp() {
        jwtConfig = new JwtConfig();
        jwtConfig.setSecret(testSecret);
        jwtConfig.setExpirationMs(3600000L);
        jwtConfig.setRefreshExpirationMs(604800000L);
        
        tokenProvider = new JwtTokenProvider(jwtConfig);

        userDetails = User.builder()
                .username("test@example.com")
                .password("password")
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_USER")))
                .build();
    }

    private String testSecret = "test-secret-key-for-jwt-token-generation-testing";

    @Test
    void testGenerateToken() {
        String token = tokenProvider.generateToken(userDetails);
        
        assertNotNull(token);
        assertTrue(token.startsWith("eyJ")); // JWT tokens start with eyJ
    }

    @Test
    void testExtractUsername() {
        String token = tokenProvider.generateToken(userDetails);
        String extractedUsername = tokenProvider.extractUsername(token);
        
        assertEquals("test@example.com", extractedUsername);
    }

    @Test
    void testExtractExpiration() {
        String token = tokenProvider.generateToken(userDetails);
        Date expiration = tokenProvider.extractExpiration(token);
        
        assertNotNull(expiration);
        assertTrue(expiration.after(new Date()));
    }

    @Test
    void testValidateToken() {
        String token = tokenProvider.generateToken(userDetails);
        
        assertTrue(tokenProvider.validateToken(token));
    }

    @Test
    void testValidateInvalidToken() {
        String invalidToken = "invalid.jwt.token";
        
        assertFalse(tokenProvider.validateToken(invalidToken));
    }

    @Test
    void testValidateExpiredToken() {
        // Create token with very short expiration
        jwtConfig.setExpirationMs(1L);
        String token = tokenProvider.generateToken(userDetails);
        
        // Wait for token to expire
        try {
            Thread.sleep(10);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        assertFalse(tokenProvider.validateToken(token));
    }

    @Test
    void testGenerateRefreshToken() {
        String refreshToken = tokenProvider.generateRefreshToken("test@example.com");
        
        assertNotNull(refreshToken);
        assertTrue(refreshToken.startsWith("eyJ"));
        assertTrue(tokenProvider.isRefreshToken(refreshToken));
    }

    @Test
    void testIsRefreshToken() {
        String accessToken = tokenProvider.generateToken(userDetails);
        String refreshToken = tokenProvider.generateRefreshToken("test@example.com");
        
        assertFalse(tokenProvider.isRefreshToken(accessToken));
        assertTrue(tokenProvider.isRefreshToken(refreshToken));
    }

    @Test
    void testExtractClaim() {
        String token = tokenProvider.generateToken(userDetails);
        String username = tokenProvider.extractClaim(token, claims -> claims.getSubject());
        
        assertEquals("test@example.com", username);
    }

    @Test
    void testGenerateTokenWithAuthentication() {
        Authentication auth = org.springframework.security.authentication.UsernamePasswordAuthenticationToken
                .authenticated(userDetails, null, userDetails.getAuthorities());
        
        String token = tokenProvider.generateToken(auth);
        
        assertNotNull(token);
        assertEquals("test@example.com", tokenProvider.extractUsername(token));
    }

    @Test
    void testTokenExpiration() {
        String token = tokenProvider.generateToken(userDetails);
        Date expiration = tokenProvider.extractExpiration(token);
        Date now = new Date();
        
        assertTrue(expiration.after(now));
        
        // Check that expiration is approximately 1 hour from now
        long diff = expiration.getTime() - now.getTime();
        assertTrue(diff > 3500000L && diff < 3700000L); // Allow some variance
    }

    @Test
    void testRefreshTokenExpiration() {
        String refreshToken = tokenProvider.generateRefreshToken("test@example.com");
        Date expiration = tokenProvider.extractExpiration(refreshToken);
        Date now = new Date();
        
        // Check that refresh token expiration is approximately 7 days from now
        long diff = expiration.getTime() - now.getTime();
        assertTrue(diff > 603000000L && diff < 605000000L); // Allow some variance
    }

    @Test
    void testValidateTokenWithoutUserDetails() {
        String token = tokenProvider.generateToken(userDetails);
        
        assertTrue(tokenProvider.validateToken(token));
    }

    @Test
    void testValidateMalformedToken() {
        String malformedToken = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.malformed.payload.signature";
        
        assertFalse(tokenProvider.validateToken(malformedToken));
    }

    @Test
    void testValidateTamperedToken() {
        String token = tokenProvider.generateToken(userDetails);
        String tamperedToken = token.substring(0, token.length() - 10) + "tampered";
        
        assertFalse(tokenProvider.validateToken(tamperedToken));
    }
}
