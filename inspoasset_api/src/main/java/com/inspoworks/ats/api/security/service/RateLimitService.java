package com.inspoworks.ats.api.security.service;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Simple in-memory rate limiting service.
 * Tracks attempts per key (e.g., email/IP) within a time window.
 * Thread-safe using ConcurrentHashMap and AtomicInteger.
 */
@Service
public class RateLimitService {

	@Value("${app.rate-limit.login.max-attempts:5}")
	private int loginMaxAttempts;

	@Value("${app.rate-limit.login.window-minutes:15}")
	private int loginWindowMinutes;

	@Value("${app.rate-limit.otp.max-attempts:3}")
	private int otpMaxAttempts;

	@Value("${app.rate-limit.otp.window-minutes:10}")
	private int otpWindowMinutes;

	@Value("${app.rate-limit.password-reset.max-attempts:3}")
	private int passwordResetMaxAttempts;

	@Value("${app.rate-limit.password-reset.window-minutes:60}")
	private int passwordResetWindowMinutes;

	// Key: "endpoint:identifier", Value: AttemptRecord
	private final ConcurrentHashMap<String, AttemptRecord> attempts = new ConcurrentHashMap<>();

	/**
	 * Check if request is allowed for login endpoint.
	 * @param identifier Email or IP address
	 * @return true if allowed, false if rate limited
	 */
	public boolean isLoginAllowed(String identifier) {
		return isAllowed("login", identifier, loginMaxAttempts, loginWindowMinutes);
	}

	/**
	 * Check if request is allowed for OTP generation endpoint.
	 * @param identifier Email or user ID
	 * @return true if allowed, false if rate limited
	 */
	public boolean isOtpGenerationAllowed(String identifier) {
		return isAllowed("otp", identifier, otpMaxAttempts, otpWindowMinutes);
	}

	/**
	 * Check if request is allowed for password reset endpoint.
	 * @param identifier Email address
	 * @return true if allowed, false if rate limited
	 */
	public boolean isPasswordResetAllowed(String identifier) {
		return isAllowed("password-reset", identifier, passwordResetMaxAttempts, passwordResetWindowMinutes);
	}

	/**
	 * Record a successful attempt (reset counter on success).
	 * @param endpoint Endpoint name
	 * @param identifier Identifier (email/IP)
	 */
	public void recordSuccess(String endpoint, String identifier) {
		String key = endpoint + ":" + identifier;
		attempts.remove(key);
	}

	/**
	 * Record a failed attempt.
	 * @param endpoint Endpoint name
	 * @param identifier Identifier (email/IP)
	 */
	public void recordFailure(String endpoint, String identifier) {
		String key = endpoint + ":" + identifier;
		attempts.compute(key, (k, v) -> {
			if (v == null) {
				return new AttemptRecord();
			}
			v.increment();
			return v;
		});
	}

	private boolean isAllowed(String endpoint, String identifier, int maxAttempts, int windowMinutes) {
		String key = endpoint + ":" + identifier;
		long now = System.currentTimeMillis();
		long windowMs = windowMinutes * 60L * 1000L;

		AttemptRecord record = attempts.computeIfAbsent(key, k -> new AttemptRecord());

		// Reset if window expired
		if (now - record.getFirstAttemptTime() > windowMs) {
			attempts.remove(key);
			return true;
		}

		// Check if exceeded max attempts
		return record.getAttempts() < maxAttempts;
	}

	/**
	 * Get remaining attempts for an identifier.
	 * @param endpoint Endpoint name
	 * @param identifier Identifier
	 * @return Remaining attempts (0 if rate limited)
	 */
	public int getRemainingAttempts(String endpoint, String identifier) {
		String key = endpoint + ":" + identifier;
		AttemptRecord record = attempts.get(key);
		if (record == null) {
			return getMaxAttemptsForEndpoint(endpoint);
		}
		long now = System.currentTimeMillis();
		long windowMs = getWindowMinutesForEndpoint(endpoint) * 60L * 1000L;
		if (now - record.getFirstAttemptTime() > windowMs) {
			return getMaxAttemptsForEndpoint(endpoint);
		}
		return Math.max(0, getMaxAttemptsForEndpoint(endpoint) - record.getAttempts());
	}

	private int getMaxAttemptsForEndpoint(String endpoint) {
		return switch (endpoint) {
			case "login" -> loginMaxAttempts;
			case "otp" -> otpMaxAttempts;
			case "password-reset" -> passwordResetMaxAttempts;
			default -> 5;
		};
	}

	private int getWindowMinutesForEndpoint(String endpoint) {
		return switch (endpoint) {
			case "login" -> loginWindowMinutes;
			case "otp" -> otpWindowMinutes;
			case "password-reset" -> passwordResetWindowMinutes;
			default -> 15;
		};
	}

	/**
	 * Internal record for tracking attempts.
	 */
	private static class AttemptRecord {
		private final AtomicInteger attempts = new AtomicInteger(1);
		private final long firstAttemptTime = System.currentTimeMillis();

		public void increment() {
			attempts.incrementAndGet();
		}

		public int getAttempts() {
			return attempts.get();
		}

		public long getFirstAttemptTime() {
			return firstAttemptTime;
		}
	}
}
