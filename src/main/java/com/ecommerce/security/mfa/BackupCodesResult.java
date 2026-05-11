package com.ecommerce.security.mfa;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BackupCodesResult {
    private boolean success;
    private String message;
    private List<String> backupCodes;
    private int expiresIn;
    
    public static class BackupCodesResultBuilder {
        private boolean success;
        private String message;
        private List<String> backupCodes;
        private int expiresIn;
        
        public BackupCodesResultBuilder success(boolean success) {
            this.success = success;
            return this;
        }
        
        public BackupCodesResultBuilder message(String message) {
            this.message = message;
            return this;
        }
        
        public BackupCodesResultBuilder backupCodes(List<String> backupCodes) {
            this.backupCodes = backupCodes;
            return this;
        }
        
        public BackupCodesResultBuilder expiresIn(int expiresIn) {
            this.expiresIn = expiresIn;
            return this;
        }
        
        public BackupCodesResult build() {
            BackupCodesResult result = new BackupCodesResult();
            result.success = this.success;
            result.message = this.message;
            result.backupCodes = this.backupCodes;
            result.expiresIn = this.expiresIn;
            return result;
        }
    }
    
    public static BackupCodesResultBuilder builder() {
        return new BackupCodesResultBuilder();
    }
}
