package com.ecommerce.security.mfa;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TwoFactorAuthResult {
    private boolean success;
    private String message;
    private String backupCodes;
    private TwoFactorStatus status;
    private int expiresIn;
    private int remainingAttempts;
    
    public static class TwoFactorAuthResultBuilder {
        private boolean success;
        private String message;
        private String backupCodes;
        private TwoFactorStatus status;
        private int expiresIn;
        private int remainingAttempts;
        
        public TwoFactorAuthResultBuilder success(boolean success) {
            this.success = success;
            return this;
        }
        
        public TwoFactorAuthResultBuilder message(String message) {
            this.message = message;
            return this;
        }
        
        public TwoFactorAuthResultBuilder backupCodes(String backupCodes) {
            this.backupCodes = backupCodes;
            return this;
        }
        
        public TwoFactorAuthResultBuilder status(TwoFactorStatus status) {
            this.status = status;
            return this;
        }
        
        public TwoFactorAuthResultBuilder expiresIn(int expiresIn) {
            this.expiresIn = expiresIn;
            return this;
        }
        
        public TwoFactorAuthResultBuilder remainingAttempts(int remainingAttempts) {
            this.remainingAttempts = remainingAttempts;
            return this;
        }
        
        public TwoFactorAuthResult build() {
            TwoFactorAuthResult result = new TwoFactorAuthResult();
            result.success = this.success;
            result.message = this.message;
            result.backupCodes = this.backupCodes;
            result.status = this.status;
            result.expiresIn = this.expiresIn;
            result.remainingAttempts = this.remainingAttempts;
            return result;
        }
    }
    
    public static TwoFactorAuthResultBuilder builder() {
        return new TwoFactorAuthResultBuilder();
    }
}
