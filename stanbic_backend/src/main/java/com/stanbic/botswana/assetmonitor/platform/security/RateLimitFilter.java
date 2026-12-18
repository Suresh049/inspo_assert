package com.stanbic.botswana.assetmonitor.platform.security;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import io.github.bucket4j.Refill;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Bucket4j per-tenant and per-IP API rate limiting filter (ported from FuelBee RateLimitFilter).
 */
@Component
@Order(2)
public class RateLimitFilter extends OncePerRequestFilter {

    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();

    @Value("${app.security.rate-limit.global.requests-per-minute:1000}")
    private int globalRequestsPerMinute;

    @Value("${app.security.rate-limit.tenant.requests-per-minute:120}")
    private int tenantRequestsPerMinute;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String tenantId = request.getHeader("X-Tenant-Id");
        String clientIp = SecurityResponseMapper.extractClientIp(request);

        boolean hasTenant = tenantId != null && !tenantId.isBlank();
        String key = hasTenant ? "tenant:" + tenantId.trim() : "ip:" + clientIp;
        int limit = hasTenant ? tenantRequestsPerMinute : globalRequestsPerMinute;

        Bucket bucket = buckets.computeIfAbsent(key, k -> createBucket(limit));
        ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);

        long resetSeconds = Instant.now().plusSeconds(60).getEpochSecond();
        response.setHeader("X-RateLimit-Limit", String.valueOf(limit));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(probe.getRemainingTokens()));
        response.setHeader("X-RateLimit-Reset", String.valueOf(resetSeconds));

        if (!probe.isConsumed()) {
            long retryAfterSeconds = Math.max(1L, probe.getNanosToWaitForRefill() / 1_000_000_000L);
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setHeader("X-RateLimit-Retry-After-Seconds", String.valueOf(retryAfterSeconds));
            response.setHeader("Retry-After", String.valueOf(retryAfterSeconds));
            response.getWriter().write("{\"error\":\"Rate limit exceeded. Please try again later.\",\"retryAfterSeconds\":" + retryAfterSeconds + "}");
            return;
        }

        filterChain.doFilter(request, response);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return "OPTIONS".equalsIgnoreCase(request.getMethod())
                || path.startsWith("/h2-console")
                || path.startsWith("/ws-asset-monitor")
                || path.equals("/api/auth/health");
    }

    private Bucket createBucket(int capacityPerMinute) {
        Bandwidth limit = Bandwidth.classic(
                capacityPerMinute,
                Refill.greedy(capacityPerMinute, Duration.ofMinutes(1))
        );
        return Bucket.builder().addLimit(limit).build();
    }
}
