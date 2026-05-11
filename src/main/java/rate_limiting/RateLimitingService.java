package rate_limiting;

import rate_limiting.RateLimitingConfig;
import rate_limiting.RateLimitingConfig.RateLimitConfig;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
public class RateLimitingService {

    private final RateLimitingConfig rateLimitingConfig;
    private static final Logger log = LoggerFactory.getLogger(RateLimitingService.class);
    
    // In-memory storage for rate limit counters: key -> (count, expiryTime)
    private final Map<String, RateLimitEntry> rateLimitEntries = new ConcurrentHashMap<>();

    static class RateLimitEntry {
        int count;
        long expiryTime;
        
        RateLimitEntry(int count, long expiryTime) {
            this.count = count;
            this.expiryTime = expiryTime;
        }
    }

    public RateLimitingService(RateLimitingConfig rateLimitingConfig) {
        this.rateLimitingConfig = rateLimitingConfig;
    }

    /**
     * Check if request is allowed based on rate limiting rules
     */
    public boolean isAllowed(String key, RateLimitType type) {
        RateLimitConfig config = getConfigForType(type);
        
        try {
            String redisKey = buildRedisKey(key, type);
            
            // Clean up expired entry
            RateLimitEntry entry = rateLimitEntries.get(redisKey);
            if (entry != null && System.currentTimeMillis() > entry.expiryTime) {
                rateLimitEntries.remove(redisKey);
                entry = null;
            }
            
            if (entry == null) {
                // First request in window
                long expiryTime = System.currentTimeMillis() + (config.getDuration() * 1000L);
                rateLimitEntries.put(redisKey, new RateLimitEntry(1, expiryTime));
                log.debug("Rate limit: First request for key {} in window {}s", redisKey, config.getDuration());
                return true;
            }
            
            if (entry.count >= config.getLimit()) {
                log.warn("Rate limit exceeded for key {}: {}/{} requests", redisKey, entry.count, config.getLimit());
                return false;
            }
            
            // Increment counter
            entry.count++;
            log.debug("Rate limit: Request {}/{} allowed for key {}", entry.count, config.getLimit(), redisKey);
            return true;
            
        } catch (Exception e) {
            log.error("Error checking rate limit for key: {}", key, e);
            // Fail open - allow request if rate limiting fails
            return true;
        }
    }

    /**
     * Check rate limit for specific user and endpoint
     */
    public boolean isAllowed(String userId, String endpoint, RateLimitType type) {
        String key = String.format("%s:%s:%s", userId, endpoint, type.name().toLowerCase());
        return isAllowed(key, type);
    }

    /**
     * Check rate limit for IP address
     */
    public boolean isAllowedForIp(String ipAddress, String endpoint, RateLimitType type) {
        String key = String.format("ip:%s:%s:%s", ipAddress, endpoint, type.name().toLowerCase());
        return isAllowed(key, type);
    }

    /**
     * Check rate limit for tenant
     */
    public boolean isAllowedForTenant(String tenantId, String endpoint, RateLimitType type) {
        String key = String.format("tenant:%s:%s:%s", tenantId, endpoint, type.name().toLowerCase());
        return isAllowed(key, type);
    }

    /**
     * Get current rate limit status
     */
    public RateLimitStatus getStatus(String key, RateLimitType type) {
        RateLimitConfig config = getConfigForType(type);
        String redisKey = buildRedisKey(key, type);
        
        try {
            RateLimitEntry entry = rateLimitEntries.get(redisKey);
            
            // Clean up expired entry
            if (entry != null && System.currentTimeMillis() > entry.expiryTime) {
                rateLimitEntries.remove(redisKey);
                entry = null;
            }
            
            int count = entry != null ? entry.count : 0;
            long remainingTime = entry != null ? Math.max(0, (entry.expiryTime - System.currentTimeMillis()) / 1000) : 0;
            
            return RateLimitStatus.builder()
                    .key(key)
                    .type(type)
                    .limit(config.getLimit())
                    .current(count)
                    .remaining(Math.max(0, config.getLimit() - count))
                    .resetTime(remainingTime)
                    .allowed(count < config.getLimit())
                    .build();
                    
        } catch (Exception e) {
            log.error("Error getting rate limit status for key: {}", key, e);
            return RateLimitStatus.builder()
                    .key(key)
                    .type(type)
                    .limit(config.getLimit())
                    .current(0)
                    .remaining(config.getLimit())
                    .resetTime(0L)
                    .allowed(true)
                    .build();
        }
    }

    /**
     * Reset rate limit for specific key
     */
    public void reset(String key, RateLimitType type) {
        String redisKey = buildRedisKey(key, type);
        try {
            rateLimitEntries.remove(redisKey);
            log.info("Rate limit reset for key: {}", redisKey);
        } catch (Exception e) {
            log.error("Error resetting rate limit for key: {}", key, e);
        }
    }

    /**
     * Reset all rate limits for user
     */
    public void resetUserLimits(String userId) {
        try {
            rateLimitEntries.keySet().removeIf(key -> key.contains(userId));
            log.info("All rate limits reset for user: {}", userId);
        } catch (Exception e) {
            log.error("Error resetting rate limits for user: {}", userId, e);
        }
    }

    /**
     * Get rate limit statistics
     */
    public RateLimitStats getStatistics(String userId) {
        try {
            int totalKeys = (int) rateLimitEntries.keySet().stream()
                    .filter(key -> key.contains(userId))
                    .count();
            
            long activeKeys = rateLimitEntries.entrySet().stream()
                    .filter(entry -> entry.getKey().contains(userId))
                    .filter(entry -> entry.getValue().expiryTime > System.currentTimeMillis())
                    .count();
            
            return RateLimitStats.builder()
                    .userId(userId)
                    .totalRateLimitKeys(totalKeys)
                    .activeRateLimitKeys((int) activeKeys)
                    .build();
                    
        } catch (Exception e) {
            log.error("Error getting rate limit statistics for user: {}", userId, e);
            return RateLimitStats.builder()
                    .userId(userId)
                    .totalRateLimitKeys(0)
                    .activeRateLimitKeys(0)
                    .build();
        }
    }

    private RateLimitConfig getConfigForType(RateLimitType type) {
        RateLimitConfig config = switch (type) {
            case LOGIN -> rateLimitingConfig.getLogin();
            case API -> rateLimitingConfig.getApi();
            case PASSWORD_RESET -> rateLimitingConfig.getPasswordReset();
            case OAUTH2 -> rateLimitingConfig.getOauth2();
            case UPLOAD -> rateLimitingConfig.getUpload();
            case EXPORT -> rateLimitingConfig.getExport();
        };
        
        // Return default config if not configured
        if (config == null) {
            log.warn("Rate limit config not found for type: {}, using default values", type);
            config = new RateLimitConfig();
            config.setLimit(100);
            config.setDuration(60);
        }
        return config;
    }

    private String buildRedisKey(String key, RateLimitType type) {
        return String.format("rate_limit:%s:%s", type.name().toLowerCase(), key);
    }

    /**
     * Clean up expired rate limit keys
     */
    public void cleanupExpiredKeys() {
        try {
            long expiredCount = rateLimitEntries.entrySet().stream()
                    .filter(entry -> entry.getValue().expiryTime <= System.currentTimeMillis())
                    .count();
            
            if (expiredCount > 0) {
                rateLimitEntries.entrySet().removeIf(entry -> entry.getValue().expiryTime <= System.currentTimeMillis());
                log.info("Cleaned up {} expired rate limit keys", expiredCount);
            }
        } catch (Exception e) {
            log.error("Error cleaning up expired rate limit keys", e);
        }
    }

    public enum RateLimitType {
        LOGIN, API, PASSWORD_RESET, OAUTH2, UPLOAD, EXPORT
    }
}
