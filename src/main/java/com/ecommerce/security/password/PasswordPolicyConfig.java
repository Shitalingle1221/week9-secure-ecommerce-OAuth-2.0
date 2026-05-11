package com.ecommerce.security.password;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "security.password")
@Data
public class PasswordPolicyConfig {
    
    private int minLength = 8;
    private int maxLength = 128;
    private boolean requireUppercase = true;
    private boolean requireLowercase = true;
    private boolean requireDigits = true;
    private boolean requireSpecialChars = true;
    private int historySize = 5;
    private boolean blockCommonPasswords = true;
    private boolean blockRepeatedChars = true;
    private boolean blockSequentialChars = true;
    private boolean checkHistory = true;
    private boolean blockUsernameSimilar = true;
    private int maxAgeDays = 90;
    
    public int getMinLength() {
        return minLength;
    }
    
    public void setMinLength(int minLength) {
        this.minLength = minLength;
    }
    
    public int getMaxLength() {
        return maxLength;
    }
    
    public void setMaxLength(int maxLength) {
        this.maxLength = maxLength;
    }
    
    public boolean isRequireUppercase() {
        return requireUppercase;
    }
    
    public void setRequireUppercase(boolean requireUppercase) {
        this.requireUppercase = requireUppercase;
    }
    
    public boolean isRequireLowercase() {
        return requireLowercase;
    }
    
    public void setRequireLowercase(boolean requireLowercase) {
        this.requireLowercase = requireLowercase;
    }
    
    public boolean isRequireDigits() {
        return requireDigits;
    }
    
    public void setRequireDigits(boolean requireDigits) {
        this.requireDigits = requireDigits;
    }
    
    public boolean isRequireSpecialChars() {
        return requireSpecialChars;
    }
    
    public void setRequireSpecialChars(boolean requireSpecialChars) {
        this.requireSpecialChars = requireSpecialChars;
    }
    
    public boolean isBlockCommonPasswords() {
        return blockCommonPasswords;
    }
    
    public void setBlockCommonPasswords(boolean blockCommonPasswords) {
        this.blockCommonPasswords = blockCommonPasswords;
    }
    
    public boolean isBlockRepeatedChars() {
        return blockRepeatedChars;
    }
    
    public void setBlockRepeatedChars(boolean blockRepeatedChars) {
        this.blockRepeatedChars = blockRepeatedChars;
    }
    
    public boolean isBlockSequentialChars() {
        return blockSequentialChars;
    }
    
    public void setBlockSequentialChars(boolean blockSequentialChars) {
        this.blockSequentialChars = blockSequentialChars;
    }
    
    public boolean isCheckHistory() {
        return checkHistory;
    }
    
    public void setCheckHistory(boolean checkHistory) {
        this.checkHistory = checkHistory;
    }
    
    public boolean isBlockUsernameSimilar() {
        return blockUsernameSimilar;
    }
    
    public void setBlockUsernameSimilar(boolean blockUsernameSimilar) {
        this.blockUsernameSimilar = blockUsernameSimilar;
    }
}
