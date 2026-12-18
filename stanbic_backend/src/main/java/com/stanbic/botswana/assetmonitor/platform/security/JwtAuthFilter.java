package com.stanbic.botswana.assetmonitor.platform.security;

import com.stanbic.botswana.assetmonitor.platform.model.AdminUser;
import com.stanbic.botswana.assetmonitor.platform.model.AppUser;
import com.stanbic.botswana.assetmonitor.platform.repository.AdminUserRepository;
import com.stanbic.botswana.assetmonitor.platform.repository.AppUserRepository;
import com.stanbic.botswana.assetmonitor.platform.multitenancy.TenantContext;
import com.stanbic.botswana.assetmonitor.platform.service.TokenBlacklistService;
import com.stanbic.botswana.assetmonitor.platform.model.UserSession;
import com.stanbic.botswana.assetmonitor.platform.repository.UserSessionRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.time.Instant;
import java.util.Collection;
import java.util.Optional;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserSessionRepository sessionRepo;
    private final AppUserRepository userRepo;
    private final AdminUserRepository adminUserRepo;
    private final TokenBlacklistService tokenBlacklistService;
    private final RbacAuthorityService rbacAuthorityService;

    public JwtAuthFilter(
            JwtService jwtService,
            UserSessionRepository sessionRepo,
            AppUserRepository userRepo,
            AdminUserRepository adminUserRepo,
            TokenBlacklistService tokenBlacklistService,
            RbacAuthorityService rbacAuthorityService) {
        this.jwtService = jwtService;
        this.sessionRepo = sessionRepo;
        this.userRepo = userRepo;
        this.adminUserRepo = adminUserRepo;
        this.tokenBlacklistService = tokenBlacklistService;
        this.rbacAuthorityService = rbacAuthorityService;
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
                    if (!authenticateToken(token, request, response)) {
                        return;
                    }
                }
            }
            filterChain.doFilter(request, response);
        } finally {
            TenantContext.clear();
        }
    }

    private boolean authenticateToken(String token, HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            Claims claims = jwtService.parseClaims(token);
            String tokenType = claims.get("type", String.class);
            if (!JwtService.TOKEN_TYPE_ACCESS.equals(tokenType)) {
                return true;
            }
            if (claims.getExpiration() == null || claims.getExpiration().toInstant().isBefore(Instant.now())) {
                return true;
            }

            String jti = claims.getId();
            if (jti != null && tokenBlacklistService.isTokenBlacklisted(jti)) {
                writeJsonError(response, HttpStatus.UNAUTHORIZED, "Token has been revoked");
                return false;
            }

            String headerPlatform = request.getHeader("X-Client-Platform");
            String tokenPlatform = claims.get("clientPlatform", String.class);
            if (headerPlatform != null && !headerPlatform.isBlank()
                    && tokenPlatform != null && !tokenPlatform.isBlank()
                    && !headerPlatform.trim().equalsIgnoreCase(tokenPlatform.trim())) {
                writeJsonError(response, HttpStatus.FORBIDDEN, "Token is not valid for this client platform");
                return false;
            }

            String sessionId = claims.get("sessionId", String.class);
            String email = claims.getSubject();
            String tokenOrgId = claims.get("orgId", String.class);
            String tokenRole = claims.get("role", String.class);

            if (sessionId == null || email == null || tokenRole == null) {
                return true;
            }

            Optional<UserSession> sessionOpt = sessionRepo.findBySessionId(sessionId);
            if (sessionOpt.isEmpty()) {
                return true;
            }

            UserSession session = sessionOpt.get();
            if (!"ACTIVE".equalsIgnoreCase(session.getStatus())) {
                return true;
            }
            if (session.getExpiresAt() != null && session.getExpiresAt().isBefore(Instant.now())) {
                session.setStatus("EXPIRED");
                sessionRepo.save(session);
                return true;
            }

            Optional<AppUser> userOpt = userRepo.findByEmailIgnoreCase(email);
            String effectiveRole;
            String baseOrgId;
            String principalEmail;
            if (userOpt.isPresent()) {
                if (!userOpt.get().isActive()) {
                    return true;
                }
                AppUser user = userOpt.get();
                effectiveRole = user.getRole() != null ? user.getRole() : tokenRole;
                baseOrgId = user.getOrgId() != null ? user.getOrgId() : tokenOrgId;
                principalEmail = user.getEmail();
            } else {
                Optional<AdminUser> adminOpt = adminUserRepo.findByEmailIgnoreCase(email);
                if (adminOpt.isEmpty() || !adminOpt.get().isActive()) {
                    return true;
                }
                AdminUser admin = adminOpt.get();
                effectiveRole = admin.getRole() != null ? admin.getRole() : tokenRole;
                baseOrgId = admin.getOrgId() != null ? admin.getOrgId() : tokenOrgId;
                principalEmail = admin.getEmail();
            }

            session.setLastActivityAt(Instant.now());
            sessionRepo.save(session);

            String requestedTenant = request.getHeader("X-Tenant-Id");
            String effectiveTenant = baseOrgId;
            if ("SYSTEM_ADMIN".equals(effectiveRole) && requestedTenant != null && !requestedTenant.isBlank()) {
                effectiveTenant = requestedTenant.trim();
            }
            TenantContext.setCurrentTenant(effectiveTenant);

            Collection<GrantedAuthority> authorities = rbacAuthorityService.resolveAuthorities(effectiveTenant, effectiveRole);
            UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                    principalEmail,
                    null,
                    authorities
            );
            auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(auth);
            return true;
        } catch (JwtException | IllegalArgumentException ex) {
            SecurityContextHolder.clearContext();
            return true;
        }
    }

    private void writeJsonError(HttpServletResponse response, HttpStatus status, String message) throws IOException {
        SecurityContextHolder.clearContext();
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("{\"error\":\"" + message.replace("\"", "\\\"") + "\"}");
    }
}
