package rate_limiting;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RateLimitStats {
    private String userId;
    private int totalRateLimitKeys;
    private int activeRateLimitKeys;
    
    public static class RateLimitStatsBuilder {
        private String userId;
        private int totalRateLimitKeys;
        private int activeRateLimitKeys;
        
        public RateLimitStatsBuilder userId(String userId) {
            this.userId = userId;
            return this;
        }
        
        public RateLimitStatsBuilder totalRateLimitKeys(int totalRateLimitKeys) {
            this.totalRateLimitKeys = totalRateLimitKeys;
            return this;
        }
        
        public RateLimitStatsBuilder activeRateLimitKeys(int activeRateLimitKeys) {
            this.activeRateLimitKeys = activeRateLimitKeys;
            return this;
        }
        
        public RateLimitStats build() {
            RateLimitStats stats = new RateLimitStats();
            stats.userId = this.userId;
            stats.totalRateLimitKeys = this.totalRateLimitKeys;
            stats.activeRateLimitKeys = this.activeRateLimitKeys;
            return stats;
        }
    }
    
    public static RateLimitStatsBuilder builder() {
        return new RateLimitStatsBuilder();
    }
}