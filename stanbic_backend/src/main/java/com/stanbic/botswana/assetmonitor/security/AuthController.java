package com.stanbic.botswana.assetmonitor.security;

import com.stanbic.botswana.assetmonitor.tenant.*;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final String POC_OTP_CODE = "482910";
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private final AppUserRepository userRepo;
    private final UserSessionRepository sessionRepo;
    private final TenantOrganizationRepository tenantRepo;
    private final OrganizationFeatureConfigRepository featureRepo;
    private final TenantProvisioningService provisioningService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RateLimitService rateLimitService;
    private final EmailService emailService;

    public AuthController(
            AppUserRepository userRepo,
            UserSessionRepository sessionRepo,
            TenantOrganizationRepository tenantRepo,
            OrganizationFeatureConfigRepository featureRepo,
            TenantProvisioningService provisioningService,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            RateLimitService rateLimitService,
            EmailService emailService) {
        this.userRepo = userRepo;
        this.sessionRepo = sessionRepo;
        this.tenantRepo = tenantRepo;
        this.featureRepo = featureRepo;
        this.provisioningService = provisioningService;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.rateLimitService = rateLimitService;
        this.emailService = emailService;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
                "status", "UP",
                "service", "stanbic-live-asset-monitor",
                "timestamp", Instant.now().toString()
        );
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(
            @RequestBody(required = false) Map<String, Object> body,
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            HttpServletRequest request) {

        String email = null;
        String password = null;
        boolean rememberMe = false;

        if (authHeader != null && authHeader.startsWith("Basic ")) {
            try {
                String decoded = new String(
                        Base64.getDecoder().decode(authHeader.substring(6).trim()),
                        StandardCharsets.UTF_8);
                int idx = decoded.indexOf(':');
                if (idx > 0) {
                    email = decoded.substring(0, idx);
                    password = decoded.substring(idx + 1);
                }
            } catch (IllegalArgumentException ignored) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(Map.of("error", "Invalid Basic authorization header"));
            }
        }

        if (body != null) {
            if ((email == null || email.isBlank()) && body.get("email") != null) {
                email = body.get("email").toString();
            }
            if ((password == null || password.isEmpty()) && body.get("password") != null) {
                password = body.get("password").toString();
            }
            if (body.get("rememberMe") instanceof Boolean rm) {
                rememberMe = rm;
            }
        }

        if (email == null || email.isBlank() || password == null || password.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Email and password are required"));
        }

        String normalizedEmail = email.trim().toLowerCase();
        String clientIp = SecurityResponseMapper.extractClientIp(request);
        String rateKey = rateLimitService.buildKey(normalizedEmail, clientIp);

        if (rateLimitService.isLockedOut(rateKey)) {
            long remaining = rateLimitService.getRemainingLockoutSeconds(rateKey);
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(Map.of(
                            "error", "Account temporarily locked due to too many failed attempts. Try again in " + remaining + "s.",
                            "lockedOut", true,
                            "remainingSeconds", remaining,
                            "attemptsRemaining", 0
                    ));
        }

        Optional<AppUser> userOpt = userRepo.findByEmailIgnoreCase(normalizedEmail);
        if (userOpt.isEmpty() || !passwordEncoder.matches(password, userOpt.get().getPasswordHash())) {
            rateLimitService.recordFailure(rateKey);
            long remainingLockout = rateLimitService.getRemainingLockoutSeconds(rateKey);
            if (remainingLockout > 0) {
                return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                        .body(Map.of(
                                "error", "Too many failed login attempts. Account locked for " + remainingLockout + "s.",
                                "lockedOut", true,
                                "remainingSeconds", remainingLockout,
                                "attemptsRemaining", 0
                        ));
            }
            int attemptsRemaining = rateLimitService.getRemainingAttempts(rateKey);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(
                            "error", "Invalid email or password",
                            "attemptsRemaining", attemptsRemaining
                    ));
        }

        AppUser user = userOpt.get();
        if (!user.isActive()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Account is deactivated. Contact your System Administrator."));
        }

        rateLimitService.reset(rateKey);

        if (user.isMfaEnabled()) {
            String challengeToken = jwtService.generateMfaChallengeToken(user, rememberMe);
            return ResponseEntity.ok(Map.of(
                    "mfaRequired", true,
                    "challengeToken", challengeToken,
                    "email", user.getEmail()
            ));
        }

        return ResponseEntity.ok(createSessionAndBuildPayload(user, rememberMe, request));
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<?> verifyOtp(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        String challengeToken = body != null && body.get("challengeToken") != null
                ? body.get("challengeToken").toString().trim()
                : "";
        String code = body != null && body.get("code") != null
                ? body.get("code").toString().trim()
                : "";

        if (challengeToken.isEmpty() || code.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Challenge token and verification code are required"));
        }

        Claims claims;
        try {
            claims = jwtService.parseClaims(challengeToken);
        } catch (JwtException | IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "MFA challenge expired or invalid"));
        }

        if (!JwtService.TOKEN_TYPE_MFA.equals(claims.get("type", String.class))
                || claims.getExpiration() == null
                || claims.getExpiration().toInstant().isBefore(Instant.now())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "MFA challenge expired or invalid"));
        }

        if (!POC_OTP_CODE.equals(code)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Invalid verification code"));
        }

        String email = claims.getSubject();
        boolean rememberMe = Boolean.TRUE.equals(claims.get("rememberMe", Boolean.class));
        Optional<AppUser> userOpt = userRepo.findByEmailIgnoreCase(email);
        if (userOpt.isEmpty() || !userOpt.get().isActive()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "User account unavailable"));
        }

        return ResponseEntity.ok(createSessionAndBuildPayload(userOpt.get(), rememberMe, request));
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        String orgName = stringVal(body, "orgName");
        String fullName = stringVal(body, "fullName");
        String email = stringVal(body, "email").toLowerCase();
        String password = body != null && body.get("password") != null ? body.get("password").toString() : "";
        String requestedPlan = stringVal(body, "planId");
        if (requestedPlan.isEmpty()) {
            requestedPlan = stringVal(body, "plan");
        }
        String plan = provisioningService.normalizePlan(requestedPlan);

        if (orgName.isEmpty() || fullName.isEmpty() || email.isEmpty() || password.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Organization name, full name, email, and password are required"));
        }
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Enter a valid work email address"));
        }
        if (password.length() < 8) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Password must be at least 8 characters"));
        }
        if (userRepo.existsByEmailIgnoreCase(email)) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "An account with this email already exists"));
        }

        String orgId = generateUniqueOrgId(orgName);
        Instant now = Instant.now();

        TenantOrganization org = new TenantOrganization();
        org.setOrgId(orgId);
        org.setOrgName(orgName);
        org.setEmail(email);
        org.setPlan(plan);
        org.setCurrency("BWP");
        org.setDateFormat("YYYY-MM-DD");
        org.setTimezone("Africa/Gaborone");
        org.setCountry("Botswana");
        org.setActive(true);
        org.setCreatedAt(now);
        if ("TRIAL".equals(plan)) {
            org.setTrialEndsAt(now.plus(14, ChronoUnit.DAYS));
        }
        tenantRepo.save(org);

        provisioningService.provisionDefaultsForOrganization(orgId, plan, email);

        AppUser user = new AppUser();
        user.setOrgId(orgId);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setFullName(fullName);
        user.setInitials(AppUser.computeInitials(fullName));
        user.setRole("SYSTEM_ADMIN");
        user.setMfaEnabled(false);
        user.setActive(true);
        user.setLanguage("en");
        user.setDateFormat("YYYY-MM-DD");
        user.setTimezone("Africa/Gaborone");
        user.setPasswordUpdatedAt(now);
        String activationToken = UUID.randomUUID().toString();
        user.setEmailVerified(false);
        user.setActivationToken(activationToken);
        user.setActivationTokenExpiresAt(now.plus(24, ChronoUnit.HOURS));
        userRepo.save(user);

        emailService.sendActivationEmail(email, fullName, orgName, activationToken);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(createSessionAndBuildPayload(user, false, request));
    }

    @GetMapping("/activate")
    public ResponseEntity<?> activateAccount(@RequestParam String token) {
        if (token == null || token.isBlank()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Activation token is required"));
        }
        Optional<AppUser> userOpt = userRepo.findByActivationToken(token.trim());
        if (userOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Invalid activation token"));
        }
        AppUser user = userOpt.get();
        if (user.getActivationTokenExpiresAt() != null
                && user.getActivationTokenExpiresAt().isBefore(Instant.now())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Activation token has expired"));
        }
        user.setEmailVerified(true);
        user.setActive(true);
        user.setActivationToken(null);
        user.setActivationTokenExpiresAt(null);
        userRepo.save(user);
        return ResponseEntity.ok(Map.of("ok", true, "message", "Account activated successfully"));
    }

    @PostMapping("/resend-activation")
    public ResponseEntity<?> resendActivation(@RequestBody Map<String, Object> body) {
        String email = stringVal(body, "email").toLowerCase();
        if (email.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Email is required"));
        }
        Optional<AppUser> userOpt = userRepo.findByEmailIgnoreCase(email);
        if (userOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "No account found for that email address"));
        }
        AppUser user = userOpt.get();
        String activationToken = UUID.randomUUID().toString();
        user.setActivationToken(activationToken);
        user.setActivationTokenExpiresAt(Instant.now().plus(24, ChronoUnit.HOURS));
        userRepo.save(user);
        emailService.sendActivationEmail(user.getEmail(), user.getFullName(), user.getOrgId(), activationToken);
        return ResponseEntity.ok(Map.of("ok", true, "message", "Activation email sent to " + user.getEmail()));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<?> forgotPassword(@RequestBody Map<String, Object> body) {
        String email = stringVal(body, "email").toLowerCase();
        if (email.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Email is required"));
        }
        Optional<AppUser> userOpt = userRepo.findByEmailIgnoreCase(email);
        if (userOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "No account found for that email address"));
        }
        AppUser user = userOpt.get();
        emailService.sendPasswordResetEmail(user.getEmail(), user.getFullName(), POC_OTP_CODE);
        return ResponseEntity.ok(Map.of(
                "ok", true,
                "email", user.getEmail(),
                "demoCode", POC_OTP_CODE,
                "message", "Verification code sent to " + user.getEmail()
        ));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        String email = stringVal(body, "email").toLowerCase();
        String code = stringVal(body, "code");
        String newPassword = body != null && body.get("newPassword") != null ? body.get("newPassword").toString() : "";

        if (email.isEmpty() || code.isEmpty() || newPassword.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Email, verification code, and new password are required"));
        }
        if (!POC_OTP_CODE.equals(code)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Invalid verification code"));
        }
        if (newPassword.length() < 8) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Password must be at least 8 characters"));
        }

        Optional<AppUser> userOpt = userRepo.findByEmailIgnoreCase(email);
        if (userOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "No account found for that email address"));
        }

        AppUser user = userOpt.get();
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setPasswordUpdatedAt(Instant.now());
        userRepo.save(user);

        String rateKey = rateLimitService.buildKey(email, SecurityResponseMapper.extractClientIp(request));
        rateLimitService.reset(rateKey);

        return ResponseEntity.ok(Map.of("ok", true, "message", "Password reset successful"));
    }

    @PostMapping("/change-password")
    public ResponseEntity<?> changePassword(@RequestBody Map<String, Object> body) {
        AppUser user = requireCurrentUser();
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"));
        }

        String currentPassword = body != null && body.get("currentPassword") != null
                ? body.get("currentPassword").toString() : "";
        String newPassword = body != null && body.get("newPassword") != null
                ? body.get("newPassword").toString() : "";

        if (currentPassword.isEmpty() || newPassword.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Current password and new password are required"));
        }
        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Current password is incorrect"));
        }
        if (newPassword.length() < 8) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "New password must be at least 8 characters"));
        }

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setPasswordUpdatedAt(Instant.now());
        userRepo.save(user);

        return ResponseEntity.ok(Map.of("ok", true, "message", "Password updated successfully"));
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            try {
                Claims claims = jwtService.parseClaims(authHeader.substring(7).trim());
                String sessionId = claims.get("sessionId", String.class);
                if (sessionId != null) {
                    sessionRepo.findBySessionId(sessionId).ifPresent(session -> {
                        session.setStatus("REVOKED");
                        sessionRepo.save(session);
                    });
                }
            } catch (JwtException | IllegalArgumentException ignored) {
                // Token already invalid/expired; logout still succeeds idempotently.
            }
        }
        return ResponseEntity.ok(Map.of("ok", true, "message", "Logged out"));
    }

    @GetMapping("/me")
    public ResponseEntity<?> me() {
        AppUser user = requireCurrentUser();
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"));
        }
        String activeOrgId = TenantContext.getCurrentTenant();
        TenantOrganization tenant = tenantRepo.findByOrgId(activeOrgId)
                .orElseGet(() -> tenantRepo.findByOrgId(user.getOrgId()).orElse(null));
        String resolvedOrgId = tenant != null ? tenant.getOrgId() : user.getOrgId();
        List<OrganizationFeatureConfig> features = featureRepo.findByOrgIdOrderByFeatureCodeAsc(resolvedOrgId);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("user", SecurityResponseMapper.toUserDto(user, tenant));
        response.put("tenant", tenant);
        response.put("features", features);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/profile")
    public ResponseEntity<?> updateProfile(@RequestBody Map<String, Object> body) {
        AppUser user = requireCurrentUser();
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"));
        }

        if (body != null) {
            if (body.containsKey("fullName")) {
                String fullName = stringVal(body, "fullName");
                if (!fullName.isEmpty()) {
                    user.setFullName(fullName);
                    user.setInitials(AppUser.computeInitials(fullName));
                }
            }
            if (body.containsKey("phoneNo")) {
                user.setPhoneNo(nullableString(body.get("phoneNo")));
            }
            if (body.containsKey("department")) {
                user.setDepartment(nullableString(body.get("department")));
            }
            if (body.containsKey("language")) {
                String lang = stringVal(body, "language");
                if (!lang.isEmpty()) user.setLanguage(lang);
            }
            if (body.containsKey("dateFormat")) {
                String df = stringVal(body, "dateFormat");
                if (!df.isEmpty()) user.setDateFormat(df);
            }
            if (body.containsKey("timezone")) {
                String tz = stringVal(body, "timezone");
                if (!tz.isEmpty()) user.setTimezone(tz);
            }
        }

        userRepo.save(user);
        TenantOrganization tenant = tenantRepo.findByOrgId(user.getOrgId()).orElse(null);
        return ResponseEntity.ok(Map.of(
                "ok", true,
                "user", SecurityResponseMapper.toUserDto(user, tenant)
        ));
    }

    private Map<String, Object> createSessionAndBuildPayload(AppUser user, boolean rememberMe, HttpServletRequest request) {
        Instant now = Instant.now();
        Instant expiresAt = jwtService.computeExpiration(now, rememberMe);
        String sessionId = UUID.randomUUID().toString();

        user.setLastLoginAt(now);
        userRepo.save(user);

        UserSession session = new UserSession();
        session.setSessionId(sessionId);
        session.setUserId(user.getId());
        session.setOrgId(user.getOrgId());
        session.setEmail(user.getEmail());
        session.setStatus("ACTIVE");
        session.setIpAddress(SecurityResponseMapper.extractClientIp(request));
        session.setUserAgent(truncate(request.getHeader("User-Agent"), 500));
        session.setCreatedAt(now);
        session.setLastActivityAt(now);
        session.setExpiresAt(expiresAt);
        sessionRepo.save(session);

        String token = jwtService.generateAccessToken(user, sessionId, rememberMe);
        TenantOrganization tenant = tenantRepo.findByOrgId(user.getOrgId()).orElse(null);
        List<OrganizationFeatureConfig> features = featureRepo.findByOrgIdOrderByFeatureCodeAsc(user.getOrgId());

        return SecurityResponseMapper.toLoginPayload(token, sessionId, expiresAt, user, tenant, features);
    }

    private AppUser requireCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth.getName() == null) {
            return null;
        }
        return userRepo.findByEmailIgnoreCase(auth.getName()).orElse(null);
    }

    private String generateUniqueOrgId(String orgName) {
        String slug = orgName.toUpperCase()
                .replaceAll("[^A-Z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        if (slug.length() > 14) {
            slug = slug.substring(0, 14);
        }
        if (slug.isEmpty()) {
            slug = "TENANT";
        }
        String candidate;
        do {
            String suffix = UUID.randomUUID().toString().substring(0, 4).toUpperCase();
            candidate = "ORG-" + slug + "-" + suffix;
        } while (tenantRepo.existsById(candidate));
        return candidate;
    }

    private static String stringVal(Map<String, Object> body, String key) {
        if (body == null || body.get(key) == null) {
            return "";
        }
        return body.get(key).toString().trim();
    }

    private static String nullableString(Object val) {
        if (val == null) return null;
        String s = val.toString().trim();
        return s.isEmpty() ? null : s;
    }

    private static String truncate(String val, int maxLen) {
        if (val == null) return null;
        return val.length() <= maxLen ? val : val.substring(0, maxLen);
    }
}
