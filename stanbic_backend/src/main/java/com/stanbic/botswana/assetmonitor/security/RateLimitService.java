package com.stanbic.botswana.assetmonitor.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory login rate limiter keyed by email@ip.
 * Locks out after maxFailedAttempts for lockoutSeconds.
 */
@Service
public class RateLimitService {

    @Value("${app.security.max-failed-attempts:5}")
    private int maxFailedAttempts;

    @Value("${app.security.lockout-seconds:60}")
    private int lockoutSeconds;

    private final ConcurrentHashMap<String, AttemptState> attempts = new ConcurrentHashMap<>();

    public String buildKey(String email, String ipAddress) {
        String normalizedEmail = email == null ? "" : email.trim().toLowerCase();
        String normalizedIp = (ipAddress == null || ipAddress.isBlank()) ? "unknown" : ipAddress.trim();
        return normalizedEmail + "@" + normalizedIp;
    }

    public boolean isLockedOut(String key) {
        return getRemainingLockoutSeconds(key) > 0;
    }

    public long getRemainingLockoutSeconds(String key) {
        AttemptState state = attempts.get(key);
        if (state == null || state.lockedUntil == null) {
            return 0;
        }
        long nowMillis = Instant.now().toEpochMilli();
        long diffMillis = state.lockedUntil - nowMillis;
        if (diffMillis <= 0) {
            attempts.remove(key, state);
            return 0;
        }
        return (diffMillis + 999) / 1000;
    }

    /**
     * Records a failed login attempt and returns the updated failure count.
     */
    public int recordFailure(String key) {
        long nowMillis = Instant.now().toEpochMilli();
        AttemptState updated = attempts.compute(key, (k, existing) -> {
            if (existing == null) {
                AttemptState created = new AttemptState();
                created.failedCount = 1;
                if (created.failedCount >= maxFailedAttempts) {
                    created.lockedUntil = nowMillis + (lockoutSeconds * 1000L);
                }
                return created;
            }
            if (existing.lockedUntil != null && existing.lockedUntil <= nowMillis) {
                existing.failedCount = 1;
                existing.lockedUntil = null;
                return existing;
            }
            existing.failedCount += 1;
            if (existing.failedCount >= maxFailedAttempts && existing.lockedUntil == null) {
                existing.lockedUntil = nowMillis + (lockoutSeconds * 1000L);
            }
            return existing;
        });
        return updated.failedCount;
    }

    public int getRemainingAttempts(String key) {
        AttemptState state = attempts.get(key);
        if (state == null) {
            return maxFailedAttempts;
        }
        if (state.lockedUntil != null && state.lockedUntil <= Instant.now().toEpochMilli()) {
            return maxFailedAttempts;
        }
        return Math.max(0, maxFailedAttempts - state.failedCount);
    }

    public void reset(String key) {
        attempts.remove(key);
    }

    public int getMaxFailedAttempts() {
        return maxFailedAttempts;
    }

    public int getLockoutSeconds() {
        return lockoutSeconds;
    }

    private static final class AttemptState {
        private int failedCount;
        private Long lockedUntil;
    }
}
