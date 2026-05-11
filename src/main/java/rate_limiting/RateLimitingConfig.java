package rate_limiting;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "rate-limiting")
@Data
public class RateLimitingConfig {
    private RateLimitConfig login;
    private RateLimitConfig api;
    private RateLimitConfig passwordReset;
    private RateLimitConfig upload;
    private RateLimitConfig export;
    private RateLimitConfig oauth2;
    
    public RateLimitConfig getLogin() {
        return login;
    }
    
    public RateLimitConfig getApi() {
        return api;
    }
    
    public RateLimitConfig getPasswordReset() {
        return passwordReset;
    }
    
    public RateLimitConfig getUpload() {
        return upload;
    }
    
    public RateLimitConfig getExport() {
        return export;
    }
    
    public RateLimitConfig getOauth2() {
        return oauth2;
    }

    @Data
    public static class RateLimitConfig {
        private int limit;
        private int duration;
        private String unit;
        
        public int getLimit() {
            return limit;
        }
        
        public int getDuration() {
            return duration;
        }
    }
}
