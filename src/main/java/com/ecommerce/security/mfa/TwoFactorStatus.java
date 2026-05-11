package com.ecommerce.security.mfa;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TwoFactorStatus {
    private boolean enabled;
    private boolean hasActiveCode;
    private boolean hasBackupCodes;
    private int remainingAttempts;
    
    public static class TwoFactorStatusBuilder {
        private boolean enabled;
        private boolean hasActiveCode;
        private boolean hasBackupCodes;
        private int remainingAttempts;
        
        public TwoFactorStatusBuilder enabled(boolean enabled) {
            this.enabled = enabled;
            return this;
        }
        
        public TwoFactorStatusBuilder hasActiveCode(boolean hasActiveCode) {
            this.hasActiveCode = hasActiveCode;
            return this;
        }
        
        public TwoFactorStatusBuilder hasBackupCodes(boolean hasBackupCodes) {
            this.hasBackupCodes = hasBackupCodes;
            return this;
        }
        
        public TwoFactorStatusBuilder remainingAttempts(int remainingAttempts) {
            this.remainingAttempts = remainingAttempts;
            return this;
        }
        
        public TwoFactorStatus build() {
            TwoFactorStatus status = new TwoFactorStatus();
            status.enabled = this.enabled;
            status.hasActiveCode = this.hasActiveCode;
            status.hasBackupCodes = this.hasBackupCodes;
            status.remainingAttempts = this.remainingAttempts;
            return status;
        }
    }
    
    public static TwoFactorStatusBuilder builder() {
        return new TwoFactorStatusBuilder();
    }
}
