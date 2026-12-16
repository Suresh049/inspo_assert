package com.stanbic.botswana.assetmonitor.security;

import com.stanbic.botswana.assetmonitor.tenant.TenantContext;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserSessionRepository sessionRepo;
    private final AppUserRepository userRepo;

    public JwtAuthFilter(
            JwtService jwtService,
            UserSessionRepository sessionRepo,
            AppUserRepository userRepo) {
        this.jwtService = jwtService;
        this.sessionRepo = sessionRepo;
        this.userRepo = userRepo;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        try {
            String authHeader = request.getHeader("Authorization");
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                String token = authHeader.substring(7).trim();
                if (!token.isEmpty()) {
                    authenticateToken(token, request);
                }
            }
            filterChain.doFilter(request, response);
        } finally {
            TenantContext.clear();
        }
    }

    private void authenticateToken(String token, HttpServletRequest request) {
        try {
            Claims claims = jwtService.parseClaims(token);
            String tokenType = claims.get("type", String.class);
            if (!JwtService.TOKEN_TYPE_ACCESS.equals(tokenType)) {
                return;
            }
            if (claims.getExpiration() == null || claims.getExpiration().toInstant().isBefore(Instant.now())) {
                return;
            }

            String sessionId = claims.get("sessionId", String.class);
            String email = claims.getSubject();
            String tokenOrgId = claims.get("orgId", String.class);
            String tokenRole = claims.get("role", String.class);

            if (sessionId == null || email == null || tokenRole == null) {
                return;
            }

            Optional<UserSession> sessionOpt = sessionRepo.findBySessionId(sessionId);
            if (sessionOpt.isEmpty()) {
                return;
            }

            UserSession session = sessionOpt.get();
            if (!"ACTIVE".equalsIgnoreCase(session.getStatus())) {
                return;
            }
            if (session.getExpiresAt() != null && session.getExpiresAt().isBefore(Instant.now())) {
                session.setStatus("EXPIRED");
                sessionRepo.save(session);
                return;
            }

            Optional<AppUser> userOpt = userRepo.findByEmailIgnoreCase(email);
            if (userOpt.isEmpty() || !userOpt.get().isActive()) {
                return;
            }

            AppUser user = userOpt.get();
            String effectiveRole = user.getRole() != null ? user.getRole() : tokenRole;
            String baseOrgId = user.getOrgId() != null ? user.getOrgId() : tokenOrgId;

            session.setLastActivityAt(Instant.now());
            sessionRepo.save(session);

            String requestedTenant = request.getHeader("X-Tenant-Id");
            String effectiveTenant = baseOrgId;
            if ("SYSTEM_ADMIN".equals(effectiveRole) && requestedTenant != null && !requestedTenant.isBlank()) {
                effectiveTenant = requestedTenant.trim();
            }
            TenantContext.setCurrentTenant(effectiveTenant);

            UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                    user.getEmail(),
                    null,
                    List.of(new SimpleGrantedAuthority("ROLE_" + effectiveRole))
            );
            auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(auth);
        } catch (JwtException | IllegalArgumentException ex) {
            SecurityContextHolder.clearContext();
        }
    }
}
