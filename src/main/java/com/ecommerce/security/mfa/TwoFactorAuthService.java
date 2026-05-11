package com.ecommerce.security.mfa;

import com.ecommerce.model.entity.User;
import java.util.concurrent.TimeUnit;
import com.ecommerce.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import java.util.List;

import java.util.Random;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class TwoFactorAuthService {

    private final UserRepository userRepository;
    private static final String MFA_KEY_PREFIX = "mfa:";
    private static final int MFA_CODE_EXPIRY_MINUTES = 5;
    private static final int MFA_CODE_LENGTH = 6;
    
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(TwoFactorAuthService.class);
    
    // In-memory storage for MFA codes and backup codes
    private final Map<String, MfaEntry> mfaEntries = new ConcurrentHashMap<>();
    
    static class MfaEntry {
        String code;
        List<String> backupCodes;
        long expiryTime;
        int failedAttempts;
        long attemptsExpiryTime;
        
        MfaEntry(String code, long expiryTime) {
            this.code = code;
            this.expiryTime = expiryTime;
        }
    }

    public TwoFactorAuthService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Generate and send 2FA code
     */
    public TwoFactorAuthResult generateAndSendCode(String email) {
        try {
            User user = userRepository.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("User not found: " + email));

            // Generate random 6-digit code
            String code = generateRandomCode();
            
            // Store code in memory with expiry
            String redisKey = MFA_KEY_PREFIX + email;
            long expiryTime = System.currentTimeMillis() + (MFA_CODE_EXPIRY_MINUTES * 60 * 1000L);
            mfaEntries.put(redisKey, new MfaEntry(code, expiryTime));
            
            // Send code (in real implementation, you'd use email/SMS service)
            boolean sent = sendTwoFactorCode(email, code, user);
            
            log.info("Generated 2FA code for user: {}", email);
            
            return TwoFactorAuthResult.builder()
                    .success(sent)
                    .message(sent ? "2FA code sent successfully" : "Failed to send 2FA code")
                    .expiresIn(MFA_CODE_EXPIRY_MINUTES * 60)
                    .build();

        } catch (Exception e) {
            log.error("Error generating 2FA code for user: {}", email, e);
            return TwoFactorAuthResult.builder()
                    .success(false)
                    .message("Error generating 2FA code")
                    .build();
        }
    }

    /**
     * Verify 2FA code
     */
    public TwoFactorAuthResult verifyCode(String email, String code) {
        try {
            String redisKey = MFA_KEY_PREFIX + email;
            MfaEntry entry = mfaEntries.get(redisKey);

            // Clean up expired entry
            if (entry != null && System.currentTimeMillis() > entry.expiryTime) {
                mfaEntries.remove(redisKey);
                entry = null;
            }

            if (entry == null) {
                return TwoFactorAuthResult.builder()
                        .success(false)
                        .message("2FA code expired or not found")
                        .build();
            }

            if (!entry.code.equals(code)) {
                // Increment failed attempts
                incrementFailedAttempts(email);
                
                return TwoFactorAuthResult.builder()
                        .success(false)
                        .message("Invalid 2FA code")
                        .remainingAttempts(getRemainingAttempts(email))
                        .build();
            }

            // Code is valid - clear it and failed attempts
            mfaEntries.remove(redisKey);
            clearFailedAttempts(email);
            
            log.info("2FA code verified successfully for user: {}", email);
            
            return TwoFactorAuthResult.builder()
                    .success(true)
                    .message("2FA code verified successfully")
                    .build();

        } catch (Exception e) {
            log.error("Error verifying 2FA code for user: {}", email, e);
            return TwoFactorAuthResult.builder()
                    .success(false)
                    .message("Error verifying 2FA code")
                    .build();
        }
    }

    /**
     * Check if 2FA is enabled for user
     */
    public boolean isTwoFactorEnabled(String email) {
        try {
            User user = userRepository.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("User not found: " + email));
            
            return user.isTwoFactorEnabled();
            
        } catch (Exception e) {
            log.error("Error checking 2FA status for user: {}", email, e);
            return false;
        }
    }

    /**
     * Enable 2FA for user
     */
    public TwoFactorAuthResult enableTwoFactor(String email, String password) {
        try {
            User user = userRepository.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("User not found: " + email));

            // In real implementation, you'd verify password first
            user.setTwoFactorEnabled(true);
            userRepository.save(user);

            log.info("2FA enabled for user: {}", email);
            
            return TwoFactorAuthResult.builder()
                    .success(true)
                    .message("2FA enabled successfully")
                    .build();

        } catch (Exception e) {
            log.error("Error enabling 2FA for user: {}", email, e);
            return TwoFactorAuthResult.builder()
                    .success(false)
                    .message("Error enabling 2FA")
                    .build();
        }
    }

    /**
     * Disable 2FA for user
     */
    public TwoFactorAuthResult disableTwoFactor(String email, String password) {
        try {
            User user = userRepository.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("User not found: " + email));

            // In real implementation, you'd verify password first
            user.setTwoFactorEnabled(false);
            userRepository.save(user);
            
            // Clear any existing 2FA codes
            String redisKey = MFA_KEY_PREFIX + email;
            mfaEntries.remove(redisKey);
            clearFailedAttempts(email);

            log.info("2FA disabled for user: {}", email);
            
            return TwoFactorAuthResult.builder()
                    .success(true)
                    .message("2FA disabled successfully")
                    .build();

        } catch (Exception e) {
            log.error("Error disabling 2FA for user: {}", email, e);
            return TwoFactorAuthResult.builder()
                    .success(false)
                    .message("Error disabling 2FA")
                    .build();
        }
    }

    /**
     * Generate backup codes
     */
    public BackupCodesResult generateBackupCodes(String email) {
        try {
            User user = userRepository.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("User not found: " + email));

            if (!user.isTwoFactorEnabled()) {
                return BackupCodesResult.builder()
                        .success(false)
                        .message("2FA is not enabled")
                        .build();
            }

            // Generate 10 backup codes
            List<String> backupCodes = new java.util.ArrayList<>();
            for (int i = 0; i < 10; i++) {
                backupCodes.add(generateRandomCode());
            }

            // Store backup codes in memory with longer expiry
            String redisKey = MFA_KEY_PREFIX + email + ":backup";
            long expiryTime = System.currentTimeMillis() + (7 * 24 * 60 * 60 * 1000L);
            MfaEntry backupEntry = new MfaEntry(null, expiryTime);
            backupEntry.backupCodes = backupCodes;
            mfaEntries.put(redisKey, backupEntry);

            log.info("Generated backup codes for user: {}", email);
            
            return BackupCodesResult.builder()
                    .success(true)
                    .backupCodes(backupCodes)
                    .expiresIn(7 * 24 * 60 * 60) // 7 days in seconds
                    .build();

        } catch (Exception e) {
            log.error("Error generating backup codes for user: {}", email, e);
            return BackupCodesResult.builder()
                    .success(false)
                    .message("Error generating backup codes")
                    .build();
        }
    }

    /**
     * Verify backup code
     */
    public TwoFactorAuthResult verifyBackupCode(String email, String code) {
        try {
            String redisKey = MFA_KEY_PREFIX + email + ":backup";
            MfaEntry backupEntry = mfaEntries.get(redisKey);

            // Clean up expired entry
            if (backupEntry != null && System.currentTimeMillis() > backupEntry.expiryTime) {
                mfaEntries.remove(redisKey);
                backupEntry = null;
            }

            if (backupEntry == null || backupEntry.backupCodes == null) {
                return TwoFactorAuthResult.builder()
                        .success(false)
                        .message("No backup codes found")
                        .build();
            }

            List<String> backupCodes = backupEntry.backupCodes;
            
            if (!backupCodes.contains(code)) {
                return TwoFactorAuthResult.builder()
                        .success(false)
                        .message("Invalid backup code")
                        .build();
            }

            // Remove used backup code
            backupCodes.remove(code);
            if (backupCodes.isEmpty()) {
                mfaEntries.remove(redisKey);
            } else {
                backupEntry.backupCodes = backupCodes;
            }

            log.info("Backup code verified successfully for user: {}", email);
            
            return TwoFactorAuthResult.builder()
                    .success(true)
                    .message("Backup code verified successfully")
                    .build();

        } catch (Exception e) {
            log.error("Error verifying backup code for user: {}", email, e);
            return TwoFactorAuthResult.builder()
                    .success(false)
                        .message("Error verifying backup code")
                        .build();
        }
    }

    private String generateRandomCode() {
        Random random = new Random();
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < MFA_CODE_LENGTH; i++) {
            code.append(random.nextInt(10));
        }
        return code.toString();
    }

    private boolean sendTwoFactorCode(String email, String code, User user) {
        // In real implementation, you'd use email/SMS service
        // For now, simulate successful sending
        log.info("Sending 2FA code {} to user: {} (phone: {})", 
                code, email, user.getPhoneNumber());
        return true;
    }

    private void incrementFailedAttempts(String email) {
        String attemptsKey = MFA_KEY_PREFIX + email + ":attempts";
        MfaEntry entry = mfaEntries.get(attemptsKey);
        if (entry == null) {
            entry = new MfaEntry(null, System.currentTimeMillis() + (15 * 60 * 1000L));
            entry.failedAttempts = 0;
            mfaEntries.put(attemptsKey, entry);
        }
        entry.failedAttempts++;
    }

    private int getRemainingAttempts(String email) {
        String attemptsKey = MFA_KEY_PREFIX + email + ":attempts";
        MfaEntry entry = mfaEntries.get(attemptsKey);
        // Clean up expired entry
        if (entry != null && System.currentTimeMillis() > entry.expiryTime) {
            mfaEntries.remove(attemptsKey);
            entry = null;
        }
        int currentAttempts = entry != null ? entry.failedAttempts : 0;
        return Math.max(0, 3 - currentAttempts); // Max 3 attempts
    }

    private void clearFailedAttempts(String email) {
        String attemptsKey = MFA_KEY_PREFIX + email + ":attempts";
        mfaEntries.remove(attemptsKey);
    }

    /**
     * Get 2FA status for user
     */
    public TwoFactorStatus getTwoFactorStatus(String email) {
        try {
            User user = userRepository.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("User not found: " + email));

            boolean hasActiveCode = mfaEntries.containsKey(MFA_KEY_PREFIX + email) && 
                    mfaEntries.get(MFA_KEY_PREFIX + email).expiryTime > System.currentTimeMillis();
            boolean hasBackupCodes = mfaEntries.containsKey(MFA_KEY_PREFIX + email + ":backup") && 
                    mfaEntries.get(MFA_KEY_PREFIX + email + ":backup").expiryTime > System.currentTimeMillis();

            return TwoFactorStatus.builder()
                    .enabled(user.isTwoFactorEnabled())
                    .hasActiveCode(hasActiveCode)
                    .hasBackupCodes(hasBackupCodes)
                    .remainingAttempts(getRemainingAttempts(email))
                    .build();

        } catch (Exception e) {
            log.error("Error getting 2FA status for user: {}", email, e);
            return TwoFactorStatus.builder()
                    .enabled(false)
                    .hasActiveCode(false)
                    .hasBackupCodes(false)
                    .remainingAttempts(0)
                    .build();
        }
    }
}
