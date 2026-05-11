package com.ecommerce.security.password;

import com.ecommerce.model.entity.User;
import com.ecommerce.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class PasswordPolicyService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final PasswordPolicyConfig passwordPolicyConfig;
    private static final Logger log = LoggerFactory.getLogger(PasswordPolicyService.class);

    // Password patterns
    private static final Pattern UPPERCASE_PATTERN = Pattern.compile("[A-Z]");
    private static final Pattern LOWERCASE_PATTERN = Pattern.compile("[a-z]");
    private static final Pattern DIGIT_PATTERN = Pattern.compile("[0-9]");
    private static final Pattern SPECIAL_CHAR_PATTERN = Pattern.compile("[!@#$%^&*()_+\\-=\\[\\]{};':\"|,.<>/?]");
    private static final Pattern COMMON_PASSWORD_PATTERN = Pattern.compile(
            "^(?=.*\\b(password|123456|qwerty|admin|letmein|welcome|abc123)\\b).*", 
            Pattern.CASE_INSENSITIVE);

    /**
     * Validate password against policy
     */
    public PasswordValidationResult validatePassword(String password) {
        List<String> errors = new ArrayList<>();

        // Check minimum length
        if (password.length() < passwordPolicyConfig.getMinLength()) {
            errors.add(String.format("Password must be at least %d characters long", passwordPolicyConfig.getMinLength()));
        }

        // Check maximum length
        if (passwordPolicyConfig.getMaxLength() > 0 && password.length() > passwordPolicyConfig.getMaxLength()) {
            errors.add(String.format("Password must not exceed %d characters", passwordPolicyConfig.getMaxLength()));
        }

        // Check uppercase requirement
        if (passwordPolicyConfig.isRequireUppercase() && !UPPERCASE_PATTERN.matcher(password).find()) {
            errors.add("Password must contain at least one uppercase letter");
        }

        // Check lowercase requirement
        if (passwordPolicyConfig.isRequireLowercase() && !LOWERCASE_PATTERN.matcher(password).find()) {
            errors.add("Password must contain at least one lowercase letter");
        }

        // Check digit requirement
        if (passwordPolicyConfig.isRequireDigits() && !DIGIT_PATTERN.matcher(password).find()) {
            errors.add("Password must contain at least one digit");
        }

        // Check special character requirement
        if (passwordPolicyConfig.isRequireSpecialChars() && !SPECIAL_CHAR_PATTERN.matcher(password).find()) {
            errors.add("Password must contain at least one special character");
        }

        // Check for common passwords
        if (passwordPolicyConfig.isBlockCommonPasswords() && COMMON_PASSWORD_PATTERN.matcher(password).matches()) {
            errors.add("Password is too common and easily guessable");
        }

        // Check for repeated characters
        if (passwordPolicyConfig.isBlockRepeatedChars() && hasRepeatedChars(password)) {
            errors.add("Password must not contain repeated characters");
        }

        // Check for sequential characters
        if (passwordPolicyConfig.isBlockSequentialChars() && hasSequentialChars(password)) {
            errors.add("Password must not contain sequential characters");
        }

        // Check password history
        if (passwordPolicyConfig.isCheckHistory() && isInPasswordHistory(password, null)) {
            errors.add("Password has been used recently");
        }

        // Check username similarity
        if (passwordPolicyConfig.isBlockUsernameSimilar() && isSimilarToUsername(password, null)) {
            errors.add("Password cannot be similar to username");
        }

        return PasswordValidationResult.builder()
                .valid(errors.isEmpty())
                .errors(errors)
                .strength(calculatePasswordStrength(password))
                .build();
    }

    /**
     * Validate password for specific user
     */
    public PasswordValidationResult validatePasswordForUser(String password, User user) {
        PasswordValidationResult result = validatePassword(password);
        
        if (result.isValid()) {
            return result;
        }

        List<String> errors = new ArrayList<>(result.getErrors());

        // Check password history for specific user
        if (passwordPolicyConfig.isCheckHistory() && isInPasswordHistory(password, user)) {
            errors.add("Password has been used recently");
        }

        // Check username similarity for specific user
        if (passwordPolicyConfig.isBlockUsernameSimilar() && isSimilarToUsername(password, user)) {
            errors.add("Password cannot be similar to username");
        }

        return PasswordValidationResult.builder()
                .valid(errors.isEmpty())
                .errors(errors)
                .strength(calculatePasswordStrength(password))
                .build();
    }

    /**
     * Check if password is in user's history
     */
    public boolean isInPasswordHistory(String newPassword, User user) {
        if (!passwordPolicyConfig.isCheckHistory() || user == null) {
            return false;
        }

        // Get user's password history (simplified - in real implementation, you'd store hashed history)
        List<String> passwordHistory = getPasswordHistory(user);
        
        return passwordHistory.stream()
                .anyMatch(oldPassword -> passwordEncoder.matches(newPassword, oldPassword));
    }

    /**
     * Add password to user's history
     */
    public void addToPasswordHistory(User user, String oldPassword) {
        if (!passwordPolicyConfig.isCheckHistory()) {
            return;
        }

        // In a real implementation, you would store hashed password history
        log.info("Added password to history for user: {}", user.getEmail());
    }

    /**
     * Get password strength score
     */
    public PasswordStrength getPasswordStrength(String password) {
        return calculatePasswordStrength(password);
    }

    /**
     * Generate random password meeting policy requirements
     */
    public String generateSecurePassword() {
        StringBuilder password = new StringBuilder();
        Random random = new Random();

        // Ensure minimum length
        int length = Math.max(passwordPolicyConfig.getMinLength(), 12);

        // Include at least one of each required character type
        if (passwordPolicyConfig.isRequireUppercase()) {
            password.append(getRandomUppercase(random));
        }
        if (passwordPolicyConfig.isRequireLowercase()) {
            password.append(getRandomLowercase(random));
        }
        if (passwordPolicyConfig.isRequireDigits()) {
            password.append(getRandomDigit(random));
        }
        if (passwordPolicyConfig.isRequireSpecialChars()) {
            password.append(getRandomSpecialChar(random));
        }

        // Fill remaining length with random characters
        while (password.length() < length) {
            password.append(getRandomChar(random));
        }

        // Shuffle the password
        return shuffleString(password.toString(), random);
    }

    /**
     * Get password policy configuration
     */
    public PasswordPolicyConfig getPolicyConfig() {
        return passwordPolicyConfig;
    }

    /**
     * Update password policy configuration
     */
    public void updatePolicyConfig(PasswordPolicyConfig newConfig) {
        log.info("Password policy configuration updated: {}", newConfig);
        // In a real implementation, you would persist this configuration
    }

    private boolean hasRepeatedChars(String password) {
        for (int i = 0; i < password.length() - 2; i++) {
            if (password.charAt(i) == password.charAt(i + 1) && 
                password.charAt(i) == password.charAt(i + 2)) {
                return true;
            }
        }
        return false;
    }

    private boolean hasSequentialChars(String password) {
        for (int i = 0; i < password.length() - 2; i++) {
            char current = password.charAt(i);
            char next = password.charAt(i + 1);
            char nextNext = password.charAt(i + 2);
            
            if ((current + 1 == next && next + 1 == nextNext) ||
                (current - 1 == next && next - 1 == nextNext)) {
                return true;
            }
        }
        return false;
    }

    private boolean isSimilarToUsername(String password, User user) {
        if (user == null || user.getEmail() == null) {
            return false;
        }

        String username = user.getEmail().toLowerCase();
        String passwordLower = password.toLowerCase();

        // Check if password contains username
        if (passwordLower.contains(username)) {
            return true;
        }

        // Check for reversed username
        String reversedUsername = new StringBuilder(username).reverse().toString();
        if (passwordLower.contains(reversedUsername)) {
            return true;
        }

        // Check for username parts
        String[] usernameParts = username.split("[@._-]");
        for (String part : usernameParts) {
            if (part.length() > 2 && passwordLower.contains(part)) {
                return true;
            }
        }

        return false;
    }

    private PasswordStrength calculatePasswordStrength(String password) {
        int score = 0;

        // Length scoring
        if (password.length() >= 8) score += 1;
        if (password.length() >= 12) score += 1;
        if (password.length() >= 16) score += 1;

        // Character variety scoring
        if (UPPERCASE_PATTERN.matcher(password).find()) score += 1;
        if (LOWERCASE_PATTERN.matcher(password).find()) score += 1;
        if (DIGIT_PATTERN.matcher(password).find()) score += 1;
        if (SPECIAL_CHAR_PATTERN.matcher(password).find()) score += 1;

        // Complexity scoring
        if (hasRepeatedChars(password)) score -= 1;
        if (hasSequentialChars(password)) score -= 1;
        if (COMMON_PASSWORD_PATTERN.matcher(password).matches()) score -= 2;

        // Determine strength level
        if (score >= 5) return PasswordStrength.VERY_STRONG;
        if (score >= 4) return PasswordStrength.STRONG;
        if (score >= 3) return PasswordStrength.MEDIUM;
        if (score >= 2) return PasswordStrength.WEAK;
        return PasswordStrength.VERY_WEAK;
    }

    private List<String> getPasswordHistory(User user) {
        // In a real implementation, you would retrieve from database
        // For now, return empty list
        return new ArrayList<>();
    }

    private char getRandomUppercase(Random random) {
        return (char) (random.nextInt(26) + 'A');
    }

    private char getRandomLowercase(Random random) {
        return (char) (random.nextInt(26) + 'a');
    }

    private char getRandomDigit(Random random) {
        return (char) (random.nextInt(10) + '0');
    }

    private char getRandomSpecialChar(Random random) {
        String specialChars = "!@#$%^&*()_+-=[]{};':\"|,.<>/?";
        return specialChars.charAt(random.nextInt(specialChars.length()));
    }

    private char getRandomChar(Random random) {
        String allChars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!@#$%^&*()_+-=[]{};':\"|,.<>/?";
        return allChars.charAt(random.nextInt(allChars.length()));
    }

    private String shuffleString(String input, Random random) {
        char[] characters = input.toCharArray();
        for (int i = characters.length - 1; i > 0; i--) {
            int index = random.nextInt(i + 1);
            char temp = characters[index];
            characters[index] = characters[i];
            characters[i] = temp;
        }
        return new String(characters);
    }

    public enum PasswordStrength {
        VERY_WEAK, WEAK, MEDIUM, STRONG, VERY_STRONG
    }
}
