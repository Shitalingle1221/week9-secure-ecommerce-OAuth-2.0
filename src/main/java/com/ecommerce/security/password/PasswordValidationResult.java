package com.ecommerce.security.password;

import com.ecommerce.security.password.PasswordPolicyService.PasswordStrength;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PasswordValidationResult {
    private boolean valid;
    private String message;
    private List<String> errors;
    private PasswordStrength strength;
    
    public boolean isValid() {
        return valid;
    }
    
    public static class PasswordValidationResultBuilder {
        private boolean valid;
        private String message;
        private List<String> errors;
        private PasswordStrength strength;
        
        public PasswordValidationResultBuilder valid(boolean valid) {
            this.valid = valid;
            return this;
        }
        
        public PasswordValidationResultBuilder message(String message) {
            this.message = message;
            return this;
        }
        
        public PasswordValidationResultBuilder errors(List<String> errors) {
            this.errors = errors;
            return this;
        }
        
        public PasswordValidationResultBuilder strength(PasswordStrength strength) {
            this.strength = strength;
            return this;
        }
        
        public PasswordValidationResult build() {
            PasswordValidationResult result = new PasswordValidationResult();
            result.valid = this.valid;
            result.message = this.message;
            result.errors = this.errors;
            result.strength = this.strength;
            return result;
        }
    }
    
    public static PasswordValidationResultBuilder builder() {
        return new PasswordValidationResultBuilder();
    }
    
    public List<String> getErrors() {
        return errors;
    }
}
