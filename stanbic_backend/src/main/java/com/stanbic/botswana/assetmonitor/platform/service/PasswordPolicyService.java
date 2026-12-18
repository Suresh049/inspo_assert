package com.stanbic.botswana.assetmonitor.platform.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Password complexity and strength validation (ported from FuelBee PasswordPolicyService).
 */
@Service
public class PasswordPolicyService {

    @Value("${app.auth.password.min-length:8}")
    private int minLength;

    @Value("${app.auth.password.max-length:128}")
    private int maxLength;

    @Value("${app.auth.password.require-uppercase:true}")
    private boolean requireUppercase;

    @Value("${app.auth.password.require-lowercase:true}")
    private boolean requireLowercase;

    @Value("${app.auth.password.require-numbers:true}")
    private boolean requireNumbers;

    @Value("${app.auth.password.require-special-chars:true}")
    private boolean requireSpecialChars;

    @Value("${app.auth.password.prevent-sequential-chars:false}")
    private boolean preventSequentialChars;

    @Value("${app.auth.password.prevent-repeated-chars:false}")
    private boolean preventRepeatedChars;

    public ValidationResult validatePassword(String password) {
        List<String> errors = new ArrayList<>();
        if (password == null || password.isEmpty()) {
            errors.add("Password is required");
            return new ValidationResult(false, errors, 0, "Weak");
        }

        if (password.length() < minLength) {
            errors.add("Password must be at least " + minLength + " characters long");
        }
        if (password.length() > maxLength) {
            errors.add("Password must not exceed " + maxLength + " characters");
        }

        boolean hasUpper = password.chars().anyMatch(Character::isUpperCase);
        boolean hasLower = password.chars().anyMatch(Character::isLowerCase);
        boolean hasDigit = password.chars().anyMatch(Character::isDigit);
        boolean hasSpecial = password.chars().anyMatch(ch -> !Character.isLetterOrDigit(ch));

        if (requireUppercase && !hasUpper) {
            errors.add("Password must contain at least one uppercase letter");
        }
        if (requireLowercase && !hasLower) {
            errors.add("Password must contain at least one lowercase letter");
        }
        if (requireNumbers && !hasDigit) {
            errors.add("Password must contain at least one number");
        }
        if (requireSpecialChars && !hasSpecial) {
            errors.add("Password must contain at least one special character");
        }
        if (preventSequentialChars && hasSequentialChars(password)) {
            errors.add("Password must not contain 3 or more sequential characters");
        }
        if (preventRepeatedChars && hasRepeatedChars(password)) {
            errors.add("Password must not contain 3 or more repeated characters in a row");
        }

        int score = calculateStrengthScore(password, hasUpper, hasLower, hasDigit, hasSpecial);
        String label = score >= 80 ? "Strong" : score >= 60 ? "Good" : score >= 40 ? "Fair" : "Weak";
        return new ValidationResult(errors.isEmpty(), errors, score, label);
    }

    public Map<String, Object> getPolicyConfig() {
        Map<String, Object> policy = new LinkedHashMap<>();
        policy.put("minLength", minLength);
        policy.put("maxLength", maxLength);
        policy.put("requireUppercase", requireUppercase);
        policy.put("requireLowercase", requireLowercase);
        policy.put("requireNumbers", requireNumbers);
        policy.put("requireSpecialChars", requireSpecialChars);
        policy.put("preventSequentialChars", preventSequentialChars);
        policy.put("preventRepeatedChars", preventRepeatedChars);
        return policy;
    }

    private int calculateStrengthScore(String password, boolean hasUpper, boolean hasLower, boolean hasDigit, boolean hasSpecial) {
        int score = 0;
        if (password.length() >= minLength) score += 25;
        if (password.length() >= 12) score += 15;
        if (hasUpper) score += 15;
        if (hasLower) score += 15;
        if (hasDigit) score += 15;
        if (hasSpecial) score += 15;
        return Math.min(100, score);
    }

    private boolean hasSequentialChars(String password) {
        for (int i = 0; i < password.length() - 2; i++) {
            char c1 = Character.toLowerCase(password.charAt(i));
            char c2 = Character.toLowerCase(password.charAt(i + 1));
            char c3 = Character.toLowerCase(password.charAt(i + 2));
            if (c2 == c1 + 1 && c3 == c2 + 1) {
                return true;
            }
        }
        return false;
    }

    private boolean hasRepeatedChars(String password) {
        for (int i = 0; i < password.length() - 2; i++) {
            char c1 = password.charAt(i);
            if (c1 == password.charAt(i + 1) && c1 == password.charAt(i + 2)) {
                return true;
            }
        }
        return false;
    }

    public record ValidationResult(boolean valid, List<String> errors, int strengthScore, String strengthLabel) {
        public String firstError() {
            return errors.isEmpty() ? "" : errors.get(0);
        }
    }
}
