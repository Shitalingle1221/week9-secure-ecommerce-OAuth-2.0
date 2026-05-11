package com.ecommerce.security.jwt;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Slf4j
public class TokenBlacklistService {

    private final Map<String, Long> blacklist = new ConcurrentHashMap<>();
    private final Map<String, String> refreshTokens = new ConcurrentHashMap<>();

    private static final String BLACKLIST_PREFIX = "blacklist:";
    private static final String REFRESH_PREFIX = "refresh:";

    // 🔴 Blacklist Access Token
    public void blacklistToken(String token, Date expiry) {
        long expiryTime = expiry.getTime();
        blacklist.put(BLACKLIST_PREFIX + token, expiryTime);
        log.info("Token blacklisted: {}", token.substring(0, Math.min(10, token.length())));
    }

    public boolean isBlacklisted(String token) {
        Long expiryTime = blacklist.get(BLACKLIST_PREFIX + token);
        if (expiryTime == null) {
            return false;
        }
        // Clean up expired entries
        if (System.currentTimeMillis() > expiryTime) {
            blacklist.remove(BLACKLIST_PREFIX + token);
            return false;
        }
        return true;
    }

    // 🔵 Refresh Token Storage
    public void storeRefreshToken(String email, String refreshToken) {
        refreshTokens.put(REFRESH_PREFIX + email, refreshToken);
        log.info("Refresh token stored for: {}", email);
    }

    public boolean isRefreshTokenValid(String email, String token) {
        String stored = refreshTokens.get(REFRESH_PREFIX + email);
        return token.equals(stored);
    }

    public void removeRefreshToken(String email) {
        refreshTokens.remove(REFRESH_PREFIX + email);
        log.info("Refresh token removed for: {}", email);
    }
}