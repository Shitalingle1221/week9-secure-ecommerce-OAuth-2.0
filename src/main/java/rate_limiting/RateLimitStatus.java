package rate_limiting;

import rate_limiting.RateLimitingService.RateLimitType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RateLimitStatus {
    private String key;
    private RateLimitType type;
    private int limit;
    private int current;
    private int remaining;
    private long resetTime; // seconds until reset
    private boolean allowed;
    
    public int getLimit() {
        return limit;
    }
    
    public long getResetTime() {
        return resetTime;
    }
    
    public int getRemaining() {
        return remaining;
    }
    
    public static RateLimitStatusBuilder builder() {
        return new RateLimitStatusBuilder();
    }
    
    public static class RateLimitStatusBuilder {
        private String key;
        private RateLimitType type;
        private int limit;
        private int current;
        private int remaining;
        private long resetTime;
        private boolean allowed;
        
        public RateLimitStatusBuilder key(String key) {
            this.key = key;
            return this;
        }
        
        public RateLimitStatusBuilder type(RateLimitType type) {
            this.type = type;
            return this;
        }
        
        public RateLimitStatusBuilder limit(int limit) {
            this.limit = limit;
            return this;
        }
        
        public RateLimitStatusBuilder current(int current) {
            this.current = current;
            return this;
        }
        
        public RateLimitStatusBuilder remaining(int remaining) {
            this.remaining = remaining;
            return this;
        }
        
        public RateLimitStatusBuilder resetTime(long resetTime) {
            this.resetTime = resetTime;
            return this;
        }
        
        public RateLimitStatusBuilder allowed(boolean allowed) {
            this.allowed = allowed;
            return this;
        }
        
        public RateLimitStatus build() {
            RateLimitStatus status = new RateLimitStatus();
            status.key = this.key;
            status.type = this.type;
            status.limit = this.limit;
            status.current = this.current;
            status.remaining = this.remaining;
            status.resetTime = this.resetTime;
            status.allowed = this.allowed;
            return status;
        }
    }
}
