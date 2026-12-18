package com.stanbic.botswana.assetmonitor.platform.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Login rate limiter keyed by email@ip with FuelBee-style progressive lockout support.
 */
@Service
public class RateLimitService {

    private static final int[] PROGRESSIVE_MINUTES = {3, 5, 15, 60, 180, 300, 420, 720, 1440};

    @Value("${app.security.max-failed-attempts:5}")
    private int maxFailedAttempts;

    @Value("${app.security.lockout-seconds:60}")
    private int lockoutSeconds;

    @Value("${app.security.progressive-lockout:true}")
    private boolean progressiveLockout;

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
            state.lockedUntil = null;
            return 0;
        }
        return (diffMillis + 999) / 1000;
    }

    public int recordFailure(String key) {
        long nowMillis = Instant.now().toEpochMilli();
        AttemptState updated = attempts.compute(key, (k, existing) -> {
            if (existing == null) {
                AttemptState created = new AttemptState();
                created.failedCount = 1;
                if (created.failedCount >= maxFailedAttempts) {
                    created.lockoutEscalations = 1;
                    created.lockedUntil = nowMillis + computeLockoutMillis(created.lockoutEscalations);
                }
                return created;
            }
            if (existing.lockedUntil != null && existing.lockedUntil <= nowMillis) {
                existing.lockedUntil = null;
            }
            existing.failedCount += 1;
            if (existing.failedCount >= maxFailedAttempts && existing.lockedUntil == null) {
                existing.lockoutEscalations += 1;
                existing.lockedUntil = nowMillis + computeLockoutMillis(existing.lockoutEscalations);
            }
            return existing;
        });
        return updated.failedCount;
    }

    private long computeLockoutMillis(int escalationCount) {
        if (!progressiveLockout) {
            return lockoutSeconds * 1000L;
        }
        int idx = Math.max(0, Math.min(escalationCount - 1, PROGRESSIVE_MINUTES.length - 1));
        long progressiveMs = PROGRESSIVE_MINUTES[idx] * 60_000L;
        return Math.max(lockoutSeconds * 1000L, progressiveMs);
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
        private int lockoutEscalations;
        private Long lockedUntil;
    }
}
