package com.stanbic.botswana.assetmonitor.platform.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Rate-limits password reset requests per email and per IP (ported from FuelBee PasswordResetRateLimitService).
 */
@Service
public class PasswordResetRateLimitService {

    @Value("${app.auth.password-reset.max-attempts:3}")
    private int maxAttempts;

    @Value("${app.auth.password-reset.window-minutes:15}")
    private int windowMinutes;

    private final ConcurrentHashMap<String, Deque<Instant>> attemptsByKey = new ConcurrentHashMap<>();

    public synchronized boolean isAllowed(String email, String ipAddress) {
        String emailKey = "email:" + (email == null ? "" : email.trim().toLowerCase());
        String ipKey = "ip:" + (ipAddress == null || ipAddress.isBlank() ? "unknown" : ipAddress.trim());

        Instant cutoff = Instant.now().minusSeconds(windowMinutes * 60L);
        if (!withinLimit(emailKey, cutoff) || !withinLimit(ipKey, cutoff)) {
            return false;
        }

        Instant now = Instant.now();
        attemptsByKey.computeIfAbsent(emailKey, k -> new ArrayDeque<>()).addLast(now);
        attemptsByKey.computeIfAbsent(ipKey, k -> new ArrayDeque<>()).addLast(now);
        return true;
    }

    private boolean withinLimit(String key, Instant cutoff) {
        Deque<Instant> queue = attemptsByKey.get(key);
        if (queue == null) {
            return true;
        }
        while (!queue.isEmpty() && queue.peekFirst().isBefore(cutoff)) {
            queue.pollFirst();
        }
        return queue.size() < maxAttempts;
    }
}
