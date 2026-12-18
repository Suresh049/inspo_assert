package com.stanbic.botswana.assetmonitor.platform.security;

import com.stanbic.botswana.assetmonitor.platform.model.AppUser;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class JwtService {

    public static final String TOKEN_TYPE_ACCESS = "ACCESS";
    public static final String TOKEN_TYPE_REFRESH = "REFRESH";
    public static final String TOKEN_TYPE_MFA = "MFA_CHALLENGE";

    @Value("${app.jwt.secret:U3RhbmJpY0JvdHN3YW5hTGl2ZUFzc2V0TW9uaXRvckpXVFNlY3JldEtleTIwMjYhISE=}")
    private String secret;

    @Value("${app.jwt.expiration-minutes:600}")
    private long expirationMinutes;

    @Value("${app.jwt.remember-me-days:4}")
    private long rememberMeDays;

    @Value("${app.jwt.refresh-token.expiration-days:7}")
    private long refreshTokenDays;

    private SecretKey signingKey;

    @PostConstruct
    public void init() {
        byte[] keyBytes;
        try {
            keyBytes = Decoders.BASE64.decode(secret.trim());
        } catch (IllegalArgumentException ex) {
            keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        }
        if (keyBytes.length < 32) {
            byte[] padded = new byte[32];
            System.arraycopy(keyBytes, 0, padded, 0, keyBytes.length);
            keyBytes = padded;
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
    }

    public String generateAccessToken(AppUser user, String sessionId, boolean rememberMe) {
        return generateAccessToken(user, sessionId, rememberMe, "WEB");
    }

    public String generateAccessToken(AppUser user, String sessionId, boolean rememberMe, String clientPlatform) {
        Instant now = Instant.now();
        Instant expiresAt = computeExpiration(now, rememberMe);

        Map<String, Object> claims = new HashMap<>();
        claims.put("type", TOKEN_TYPE_ACCESS);
        claims.put("userId", user.getId());
        claims.put("orgId", user.getOrgId());
        claims.put("role", user.getRole());
        claims.put("sessionId", sessionId);
        claims.put("fullName", user.getFullName());
        claims.put("clientPlatform", clientPlatform != null && !clientPlatform.isBlank() ? clientPlatform : "WEB");

        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .claims(claims)
                .subject(user.getEmail())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .signWith(signingKey)
                .compact();
    }

    public String generateRefreshToken(AppUser user, String sessionId, boolean rememberMe, String clientPlatform) {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(refreshTokenDays, ChronoUnit.DAYS);

        Map<String, Object> claims = new HashMap<>();
        claims.put("type", TOKEN_TYPE_REFRESH);
        claims.put("userId", user.getId());
        claims.put("orgId", user.getOrgId());
        claims.put("role", user.getRole());
        claims.put("sessionId", sessionId);
        claims.put("rememberMe", rememberMe);
        claims.put("clientPlatform", clientPlatform != null && !clientPlatform.isBlank() ? clientPlatform : "WEB");

        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .claims(claims)
                .subject(user.getEmail())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .signWith(signingKey)
                .compact();
    }

    public String generateMfaChallengeToken(AppUser user, boolean rememberMe) {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(5, ChronoUnit.MINUTES);

        Map<String, Object> claims = new HashMap<>();
        claims.put("type", TOKEN_TYPE_MFA);
        claims.put("userId", user.getId());
        claims.put("orgId", user.getOrgId());
        claims.put("rememberMe", rememberMe);

        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .claims(claims)
                .subject(user.getEmail())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .signWith(signingKey)
                .compact();
    }

    public Instant computeExpiration(Instant from, boolean rememberMe) {
        return rememberMe
                ? from.plus(rememberMeDays, ChronoUnit.DAYS)
                : from.plus(expirationMinutes, ChronoUnit.MINUTES);
    }

    public Instant computeRefreshExpiration(Instant from) {
        return from.plus(refreshTokenDays, ChronoUnit.DAYS);
    }

    public Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public boolean isTokenValid(String token) {
        try {
            Claims claims = parseClaims(token);
            Date expiration = claims.getExpiration();
            return expiration != null && expiration.after(new Date());
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }
}
