package com.ecommerce.controller;

import com.ecommerce.model.dto.LoginRequest;
import com.ecommerce.security.jwt.JwtTokenProvider;
import com.ecommerce.security.jwt.TokenBlacklistService;
import com.ecommerce.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Date;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AuthenticationManager authenticationManager;

    @MockBean
    private JwtTokenProvider tokenProvider;

    @MockBean
    private UserService userService;

    @MockBean
    private TokenBlacklistService tokenBlacklistService;

    private LoginRequest validLoginRequest;
    private Authentication mockAuthentication;

    @BeforeEach
    void setUp() {
        validLoginRequest = new LoginRequest();
        validLoginRequest.setEmail("test@example.com");
        validLoginRequest.setPassword("password123");

        mockAuthentication = mock(Authentication.class);
        when(mockAuthentication.getName()).thenReturn("test@example.com");
        when(mockAuthentication.getAuthorities()).thenReturn(java.util.List.of());
    }

    @Test
    void testLoginSuccess() throws Exception {
        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenReturn(mockAuthentication);
        when(tokenProvider.generateToken(mockAuthentication)).thenReturn("mock.jwt.token");
        when(tokenProvider.generateRefreshToken("test@example.com")).thenReturn("mock.refresh.token");
        when(tokenProvider.getExpirationMs()).thenReturn(3600000L);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validLoginRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("mock.jwt.token"))
                .andExpect(jsonPath("$.refreshToken").value("mock.refresh.token"))
                .andExpect(jsonPath("$.type").value("Bearer"))
                .andExpect(jsonPath("$.username").value("test@example.com"))
                .andExpect(jsonPath("$.email").value("test@example.com"));

        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
        verify(tokenProvider).generateToken(mockAuthentication);
        verify(tokenProvider).generateRefreshToken("test@example.com");
    }

    @Test
    void testLoginFailure() throws Exception {
        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenThrow(new BadCredentialsException("Invalid credentials"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validLoginRequest)))
                .andExpect(status().isUnauthorized());

        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
    }

    @Test
    void testLoginWithInvalidEmail() throws Exception {
        LoginRequest invalidRequest = new LoginRequest();
        invalidRequest.setEmail("invalid-email");
        invalidRequest.setPassword("password123");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testRefreshTokenSuccess() throws Exception {
        Map<String, String> refreshRequest = Map.of("refreshToken", "valid.refresh.token");
        
        when(tokenProvider.isRefreshToken("valid.refresh.token")).thenReturn(true);
        when(tokenProvider.validateToken("valid.refresh.token")).thenReturn(true);
        when(tokenProvider.extractUsername("valid.refresh.token")).thenReturn("test@example.com");
        when(tokenProvider.generateToken(any(UserDetails.class))).thenReturn("new.jwt.token");
        when(tokenProvider.getExpirationMs()).thenReturn(3600000L);

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(refreshRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("new.jwt.token"))
                .andExpect(jsonPath("$.type").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(3600000));

        verify(tokenProvider).isRefreshToken("valid.refresh.token");
        verify(tokenProvider).validateToken("valid.refresh.token");
        verify(tokenProvider).generateToken(any(UserDetails.class));
    }

    @Test
    void testRefreshTokenWithInvalidToken() throws Exception {
        Map<String, String> refreshRequest = Map.of("refreshToken", "invalid.refresh.token");
        
        when(tokenProvider.isRefreshToken("invalid.refresh.token")).thenReturn(false);

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(refreshRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Invalid refresh token"));
    }

    @Test
    void testRefreshTokenWithExpiredToken() throws Exception {
        Map<String, String> refreshRequest = Map.of("refreshToken", "expired.refresh.token");
        
        when(tokenProvider.isRefreshToken("expired.refresh.token")).thenReturn(true);
        when(tokenProvider.validateToken("expired.refresh.token")).thenReturn(false);

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(refreshRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Expired refresh token"));
    }

    @Test
    void testLogoutSuccess() throws Exception {
        String token = "valid.jwt.token";
        when(tokenProvider.validateToken(token)).thenReturn(true);
        when(tokenProvider.extractExpiration(token)).thenReturn(new Date(System.currentTimeMillis() + 3600000));

        mockMvc.perform(post("/api/auth/logout")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Logout successful"));

        verify(tokenBlacklistService).blacklistToken(eq(token), any(Date.class));
    }

    @Test
    void testLogoutWithoutToken() throws Exception {
        mockMvc.perform(post("/api/auth/logout"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Logout successful"));
    }

    @Test
    void testValidateTokenSuccess() throws Exception {
        String token = "valid.jwt.token";
        when(tokenProvider.validateToken(token)).thenReturn(true);
        when(tokenBlacklistService.isBlacklisted(token)).thenReturn(false);
        when(tokenProvider.extractUsername(token)).thenReturn("test@example.com");

        mockMvc.perform(get("/api/auth/validate")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.username").value("test@example.com"));
    }

    @Test
    void testValidateInvalidToken() throws Exception {
        String token = "invalid.jwt.token";
        when(tokenProvider.validateToken(token)).thenReturn(false);

        mockMvc.perform(get("/api/auth/validate")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.valid").value(false));
    }

    @Test
    void testValidateBlacklistedToken() throws Exception {
        String token = "blacklisted.jwt.token";
        when(tokenProvider.validateToken(token)).thenReturn(true);
        when(tokenBlacklistService.isBlacklisted(token)).thenReturn(true);

        mockMvc.perform(get("/api/auth/validate")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.valid").value(false));
    }

    @Test
    void testValidateWithoutToken() throws Exception {
        mockMvc.perform(get("/api/auth/validate"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.valid").value(false));
    }

    @Test
    void testLoginWithMissingFields() throws Exception {
        LoginRequest incompleteRequest = new LoginRequest();
        incompleteRequest.setEmail("test@example.com");
        // Missing password

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(incompleteRequest)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testRefreshTokenWithMissingToken() throws Exception {
        Map<String, String> emptyRequest = Map.of();

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(emptyRequest)))
                .andExpect(status().isBadRequest());
    }
}
