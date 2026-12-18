package com.stanbic.botswana.assetmonitor.platform.controller;

import com.stanbic.botswana.assetmonitor.platform.model.AdminUser;
import com.stanbic.botswana.assetmonitor.platform.model.AppUser;
import com.stanbic.botswana.assetmonitor.platform.repository.AdminUserRepository;
import com.stanbic.botswana.assetmonitor.platform.repository.AppUserRepository;
import com.stanbic.botswana.assetmonitor.platform.security.RbacAuthorityService;
import com.stanbic.botswana.assetmonitor.platform.service.EmailService;
import com.stanbic.botswana.assetmonitor.platform.security.JwtService;
import com.stanbic.botswana.assetmonitor.platform.service.LoginHistoryService;
import com.stanbic.botswana.assetmonitor.platform.model.OrganizationFeatureConfig;
import com.stanbic.botswana.assetmonitor.platform.repository.OrganizationFeatureConfigRepository;
import com.stanbic.botswana.assetmonitor.platform.service.PasswordHistoryService;
import com.stanbic.botswana.assetmonitor.platform.service.PasswordPolicyService;
import com.stanbic.botswana.assetmonitor.platform.service.PasswordResetRateLimitService;
import com.stanbic.botswana.assetmonitor.platform.service.RateLimitService;
import com.stanbic.botswana.assetmonitor.platform.security.SecurityResponseMapper;
import com.stanbic.botswana.assetmonitor.platform.multitenancy.TenantContext;
import com.stanbic.botswana.assetmonitor.platform.model.TenantOrganization;
import com.stanbic.botswana.assetmonitor.platform.repository.TenantOrganizationRepository;
import com.stanbic.botswana.assetmonitor.platform.service.TenantProvisioningService;
import com.stanbic.botswana.assetmonitor.platform.service.TokenBlacklistService;
import com.stanbic.botswana.assetmonitor.platform.model.UserSession;
import com.stanbic.botswana.assetmonitor.platform.repository.UserSessionRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final AppUserRepository userRepo;
    private final AdminUserRepository adminUserRepo;
    private final UserSessionRepository sessionRepo;
    private final TenantOrganizationRepository tenantRepo;
    private final OrganizationFeatureConfigRepository featureRepo;
    private final TenantProvisioningService provisioningService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RateLimitService rateLimitService;
    private final EmailService emailService;
    private final PasswordPolicyService passwordPolicyService;
    private final PasswordHistoryService passwordHistoryService;
    private final PasswordResetRateLimitService passwordResetRateLimitService;
    private final TokenBlacklistService tokenBlacklistService;
    private final LoginHistoryService loginHistoryService;
    private final RbacAuthorityService rbacAuthorityService;
    private final JdbcTemplate jdbcTemplate;

    @Value("${app.auth.password-reset.expiration-hours:1}")
    private long passwordResetExpirationHours;

    public AuthController(
            AppUserRepository userRepo,
            AdminUserRepository adminUserRepo,
            UserSessionRepository sessionRepo,
            TenantOrganizationRepository tenantRepo,
            OrganizationFeatureConfigRepository featureRepo,
            TenantProvisioningService provisioningService,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            RateLimitService rateLimitService,
            EmailService emailService,
            PasswordPolicyService passwordPolicyService,
            PasswordHistoryService passwordHistoryService,
            PasswordResetRateLimitService passwordResetRateLimitService,
            TokenBlacklistService tokenBlacklistService,
            LoginHistoryService loginHistoryService,
            RbacAuthorityService rbacAuthorityService,
            JdbcTemplate jdbcTemplate) {
        this.userRepo = userRepo;
        this.adminUserRepo = adminUserRepo;
        this.sessionRepo = sessionRepo;
        this.tenantRepo = tenantRepo;
        this.featureRepo = featureRepo;
        this.provisioningService = provisioningService;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.rateLimitService = rateLimitService;
        this.emailService = emailService;
        this.passwordPolicyService = passwordPolicyService;
        this.passwordHistoryService = passwordHistoryService;
        this.passwordResetRateLimitService = passwordResetRateLimitService;
        this.tokenBlacklistService = tokenBlacklistService;
        this.loginHistoryService = loginHistoryService;
        this.rbacAuthorityService = rbacAuthorityService;
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
                "status", "UP",
                "service", "stanbic-live-asset-monitor",
                "timestamp", Instant.now().toString()
        );
    }

    @GetMapping("/password-policy")
    public Map<String, Object> getPasswordPolicy() {
        return passwordPolicyService.getPolicyConfig();
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(
            @RequestBody(required = false) Map<String, Object> body,
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestHeader(value = "X-Client-Platform", required = false) String clientPlatform,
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
            loginHistoryService.recordEvent(null, normalizedEmail, null, "LOCKED_OUT", request, "Account temporarily locked");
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
                loginHistoryService.recordEvent(userOpt.orElse(null), normalizedEmail,
                        userOpt.map(AppUser::getOrgId).orElse(null), "LOCKED_OUT", request, "Max failed attempts reached");
                userOpt.ifPresent(u -> emailService.sendAccountLockoutEmail(u.getEmail(), u.getFullName(), clientIp, remainingLockout));
                return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                        .body(Map.of(
                                "error", "Too many failed login attempts. Account locked for " + remainingLockout + "s.",
                                "lockedOut", true,
                                "remainingSeconds", remainingLockout,
                                "attemptsRemaining", 0
                        ));
            }
            loginHistoryService.recordEvent(userOpt.orElse(null), normalizedEmail,
                    userOpt.map(AppUser::getOrgId).orElse(null), "LOGIN_FAILED", request, "Invalid credentials");
            int attemptsRemaining = rateLimitService.getRemainingAttempts(rateKey);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(
                            "error", "Invalid email or password",
                            "attemptsRemaining", attemptsRemaining
                    ));
        }

        AppUser user = userOpt.get();
        Optional<AdminUser> adminOpt = adminUserRepo.findByEmailIgnoreCase(normalizedEmail);
        if (adminOpt.isPresent() && !adminOpt.get().isEmailVerified()
                && "PENDING_VERIFICATION".equalsIgnoreCase(adminOpt.get().getStatus())) {
            loginHistoryService.recordEvent(user, normalizedEmail, user.getOrgId(), "LOGIN_FAILED", request, "Email not verified");
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of(
                            "error", "Please verify your email and set your password before signing in.",
                            "verificationRequired", true
                    ));
        }
        if (!user.isActive()) {
            loginHistoryService.recordEvent(user, normalizedEmail, user.getOrgId(), "LOGIN_FAILED", request, "Account deactivated");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Account is deactivated. Contact your System Administrator."));
        }

        rateLimitService.reset(rateKey);

        if (user.isMfaEnabled()) {
            String otpCode = generateSixDigitCode();
            user.setMfaOtpCode(otpCode);
            user.setMfaOtpExpiresAt(Instant.now().plus(5, ChronoUnit.MINUTES));
            userRepo.save(user);

            emailService.sendMfaOtpEmail(user.getEmail(), user.getFullName(), otpCode, 5);
            loginHistoryService.recordEvent(user, user.getEmail(), user.getOrgId(), "MFA_CHALLENGE", request, null);

            String challengeToken = jwtService.generateMfaChallengeToken(user, rememberMe);
            Map<String, Object> mfaResp = new LinkedHashMap<>();
            mfaResp.put("mfaRequired", true);
            mfaResp.put("challengeToken", challengeToken);
            mfaResp.put("email", user.getEmail());
            if (!emailService.isMailConfigured()) {
                mfaResp.put("demoOtpCode", otpCode);
            }
            return ResponseEntity.ok(mfaResp);
        }

        loginHistoryService.recordEvent(user, user.getEmail(), user.getOrgId(), "LOGIN_SUCCESS", request, null);
        return ResponseEntity.ok(createSessionAndBuildPayload(user, rememberMe, clientPlatform, request));
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<?> verifyOtp(
            @RequestBody Map<String, Object> body,
            @RequestHeader(value = "X-Client-Platform", required = false) String clientPlatform,
            HttpServletRequest request) {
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

        String email = claims.getSubject();
        boolean rememberMe = Boolean.TRUE.equals(claims.get("rememberMe", Boolean.class));
        Optional<AppUser> userOpt = userRepo.findByEmailIgnoreCase(email);
        if (userOpt.isEmpty() || !userOpt.get().isActive()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "User account unavailable"));
        }

        AppUser user = userOpt.get();
        if (user.getMfaOtpCode() == null
                || user.getMfaOtpExpiresAt() == null
                || user.getMfaOtpExpiresAt().isBefore(Instant.now())
                || !user.getMfaOtpCode().equals(code)) {
            loginHistoryService.recordEvent(user, email, user.getOrgId(), "LOGIN_FAILED", request, "Invalid or expired MFA code");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Invalid or expired verification code"));
        }

        user.setMfaOtpCode(null);
        user.setMfaOtpExpiresAt(null);
        userRepo.save(user);

        loginHistoryService.recordEvent(user, user.getEmail(), user.getOrgId(), "LOGIN_SUCCESS", request, null);
        return ResponseEntity.ok(createSessionAndBuildPayload(user, rememberMe, clientPlatform, request));
    }

    @PostMapping({"/token/refresh", "/refresh"})
    public ResponseEntity<?> refreshToken(
            @RequestBody Map<String, Object> body,
            @RequestHeader(value = "X-Client-Platform", required = false) String clientPlatform,
            HttpServletRequest request) {
        String refreshToken = body != null && body.get("refreshToken") != null
                ? body.get("refreshToken").toString().trim()
                : "";
        if (refreshToken.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Refresh token is required"));
        }

        Claims claims;
        try {
            claims = jwtService.parseClaims(refreshToken);
        } catch (JwtException | IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Invalid or expired refresh token"));
        }

        if (!JwtService.TOKEN_TYPE_REFRESH.equals(claims.get("type", String.class))
                || claims.getExpiration() == null
                || claims.getExpiration().toInstant().isBefore(Instant.now())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Invalid or expired refresh token"));
        }

        String jti = claims.getId();
        if (jti != null && tokenBlacklistService.isTokenBlacklisted(jti)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Refresh token has been revoked"));
        }

        String sessionId = claims.get("sessionId", String.class);
        String email = claims.getSubject();
        boolean rememberMe = Boolean.TRUE.equals(claims.get("rememberMe", Boolean.class));

        Optional<AppUser> userOpt = userRepo.findByEmailIgnoreCase(email);
        if (userOpt.isEmpty() || !userOpt.get().isActive()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "User account unavailable"));
        }

        Optional<UserSession> sessionOpt = sessionId != null ? sessionRepo.findBySessionId(sessionId) : Optional.empty();
        if (sessionOpt.isEmpty() || !"ACTIVE".equalsIgnoreCase(sessionOpt.get().getStatus())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Session is no longer active"));
        }

        AppUser user = userOpt.get();
        UserSession session = sessionOpt.get();

        // Rotate refresh token: blacklist old jti
        if (jti != null) {
            tokenBlacklistService.blacklistToken(jti, user.getEmail(), user.getOrgId(),
                    claims.getExpiration().toInstant(), "TOKEN_ROTATION");
        }

        Instant now = Instant.now();
        Instant newExpiresAt = jwtService.computeExpiration(now, rememberMe);
        session.setLastActivityAt(now);
        session.setExpiresAt(newExpiresAt);
        sessionRepo.save(session);

        String platform = clientPlatform != null && !clientPlatform.isBlank()
                ? clientPlatform
                : claims.get("clientPlatform", String.class);
        String newAccessToken = jwtService.generateAccessToken(user, sessionId, rememberMe, platform);
        String newRefreshToken = jwtService.generateRefreshToken(user, sessionId, rememberMe, platform);

        TenantOrganization tenant = tenantRepo.findByOrgId(user.getOrgId()).orElse(null);
        List<OrganizationFeatureConfig> features = featureRepo.findByOrgIdOrderByFeatureCodeAsc(user.getOrgId());

        loginHistoryService.recordEvent(user, user.getEmail(), user.getOrgId(), "TOKEN_REFRESH", request, null);
        return ResponseEntity.ok(SecurityResponseMapper.toLoginPayload(
                newAccessToken, newRefreshToken, sessionId, newExpiresAt, user, tenant, features));
    }

    /**
     * FuelBee-style organization signup: creates organization (PENDING_ACTIVATION),
     * platform AdminUser (emailVerified=false), provisions tenant schema & RBAC roles,
     * sends verification email, and requires email verification + password setup before login.
     */
    @PostMapping("/signup")
    public ResponseEntity<?> signup(@RequestBody Map<String, Object> body) {
        String orgName = stringVal(body, "orgName");
        if (orgName.isEmpty()) {
            orgName = stringVal(body, "organizationName");
        }
        String firstName = stringVal(body, "firstName");
        String lastName = stringVal(body, "lastName");
        String fullName = stringVal(body, "fullName");
        if (fullName.isEmpty() && (!firstName.isEmpty() || !lastName.isEmpty())) {
            fullName = (firstName + " " + lastName).trim();
        }
        if (firstName.isEmpty() && !fullName.isEmpty()) {
            String[] parts = fullName.split("\\s+", 2);
            firstName = parts[0];
            lastName = parts.length > 1 ? parts[1] : parts[0];
        }
        String email = stringVal(body, "email").toLowerCase();
        String phone = stringVal(body, "phone");
        if (phone.isEmpty()) phone = stringVal(body, "phoneNo");
        String address = stringVal(body, "address");
        if (address.isEmpty()) address = stringVal(body, "addressLine");
        String companySize = stringVal(body, "companySize");
        if (companySize.isEmpty()) companySize = stringVal(body, "employeeRange");
        String industry = stringVal(body, "industry");
        boolean agreeToTerms = body != null && Boolean.TRUE.equals(body.get("agreeToTerms"));
        String plan = provisioningService.normalizePlan(stringVal(body, "planId"));

        if (orgName.isEmpty() || fullName.isEmpty() || email.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "First name, last name, work email, and organization name are required"));
        }
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Enter a valid work email address"));
        }
        if (userRepo.existsByEmailIgnoreCase(email) || adminUserRepo.existsByEmailIgnoreCase(email)) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "An account with this email already exists"));
        }

        String orgId = toOrgSlug(orgName);
        if (tenantRepo.existsById(orgId) || tenantRepo.existsByOrgNameIgnoreCase(orgName)) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "Already created organization: " + orgName));
        }
        Instant now = Instant.now();
        String tempPassword = "Tmp@" + UUID.randomUUID().toString().substring(0, 8) + "9aB!";
        String encodedTemp = passwordEncoder.encode(tempPassword);
        String verificationToken = UUID.randomUUID().toString();

        TenantOrganization org = new TenantOrganization();
        org.setOrgId(orgId);
        org.setOrgName(orgName);
        org.setEmail(email);
        if (!phone.isEmpty()) org.setPhoneNo(phone);
        if (!address.isEmpty()) org.setAddressLine(address);
        if (!companySize.isEmpty()) org.setEmployeeRange(companySize);
        if (!industry.isEmpty()) org.setIndustry(industry);
        org.setPlan(plan);
        org.setStatus("PENDING_ACTIVATION");
        org.setAgreeToTerms(agreeToTerms);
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

        AdminUser admin = new AdminUser();
        admin.setOrgId(orgId);
        admin.setUsername(email);
        admin.setEmail(email);
        admin.setPasswordHash(encodedTemp);
        admin.setFirstName(firstName);
        admin.setLastName(lastName.isEmpty() ? firstName : lastName);
        admin.setFullName(fullName);
        if (!phone.isEmpty()) admin.setPhone(phone);
        admin.setRole("SYSTEM_ADMIN");
        admin.setStatus("PENDING_VERIFICATION");
        admin.setEmailVerified(false);
        admin.setEmailVerificationToken(verificationToken);
        admin.setEmailVerificationExpires(now.plus(24, ChronoUnit.HOURS));
        admin.setPasswordChangeRequired(true);
        admin.setAgreeToTerms(agreeToTerms);
        admin.setActive(true);
        adminUserRepo.save(admin);

        AppUser user = new AppUser();
        user.setOrgId(orgId);
        user.setEmail(email);
        user.setPasswordHash(encodedTemp);
        user.setFullName(fullName);
        user.setInitials(AppUser.computeInitials(fullName));
        if (!phone.isEmpty()) user.setPhoneNo(phone);
        user.setRole("SYSTEM_ADMIN");
        user.setMfaEnabled(false);
        user.setActive(true);
        user.setLanguage("en");
        user.setDateFormat("YYYY-MM-DD");
        user.setTimezone("Africa/Gaborone");
        user.setPasswordUpdatedAt(now);
        user.setEmailVerified(false);
        user.setActivationToken(verificationToken);
        user.setActivationTokenExpiresAt(now.plus(24, ChronoUnit.HOURS));
        userRepo.save(user);

        insertTenantUser(orgId, email, encodedTemp, firstName, lastName.isEmpty() ? firstName : lastName, fullName, phone, "SYSTEM_ADMIN", false);
        emailService.sendActivationEmail(email, fullName, orgName, verificationToken);

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("ok", true);
        resp.put("message", "Registration done successfully, please check your email");
        resp.put("orgId", orgId);
        resp.put("email", email);
        resp.put("verificationRequired", true);
        if (!emailService.isMailConfigured()) {
            resp.put("verificationToken", verificationToken);
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(resp);
    }

    @GetMapping("/verify-email")
    public ResponseEntity<?> verifyEmailToken(@RequestParam String token) {
        if (token == null || token.isBlank()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Verification token is required"));
        }
        Optional<AdminUser> adminOpt = adminUserRepo.findByEmailVerificationToken(token.trim());
        if (adminOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Invalid or expired verification token"));
        }
        AdminUser admin = adminOpt.get();
        if (admin.getEmailVerificationExpires() != null
                && admin.getEmailVerificationExpires().isBefore(Instant.now())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Verification token has expired"));
        }
        String orgName = tenantRepo.findByOrgId(admin.getOrgId())
                .map(TenantOrganization::getOrgName)
                .orElse(admin.getOrgId());

        return ResponseEntity.ok(Map.of(
                "ok", true,
                "email", admin.getEmail(),
                "fullName", admin.getFullName(),
                "orgName", orgName,
                "requiresPasswordSetup", admin.isPasswordChangeRequired()
        ));
    }

    @PostMapping("/set-password")
    public ResponseEntity<?> setPasswordFromVerification(@RequestBody Map<String, Object> body) {
        String token = stringVal(body, "token");
        String password = body != null && body.get("password") != null ? body.get("password").toString() : "";
        if (token.isEmpty() || password.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Verification token and password are required"));
        }
        Optional<AdminUser> adminOpt = adminUserRepo.findByEmailVerificationToken(token);
        if (adminOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Invalid or expired verification token"));
        }
        AdminUser admin = adminOpt.get();
        if (admin.getEmailVerificationExpires() != null
                && admin.getEmailVerificationExpires().isBefore(Instant.now())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Verification token has expired"));
        }
        PasswordPolicyService.ValidationResult policyResult = passwordPolicyService.validatePassword(password);
        if (!policyResult.valid()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", policyResult.firstError(), "errors", policyResult.errors()));
        }

        Instant now = Instant.now();
        String encoded = passwordEncoder.encode(password);

        admin.setPasswordHash(encoded);
        admin.setEmailVerified(true);
        admin.setStatus("ACTIVE");
        admin.setPasswordChangeRequired(false);
        admin.setEmailVerificationToken(null);
        admin.setEmailVerificationExpires(null);
        adminUserRepo.save(admin);

        userRepo.findByEmailIgnoreCase(admin.getEmail()).ifPresent(u -> {
            u.setPasswordHash(encoded);
            u.setEmailVerified(true);
            u.setActive(true);
            u.setPasswordUpdatedAt(now);
            u.setActivationToken(null);
            u.setActivationTokenExpiresAt(null);
            AppUser saved = userRepo.save(u);
            passwordHistoryService.recordPassword(saved.getId(), encoded);
        });

        tenantRepo.findByOrgId(admin.getOrgId()).ifPresent(org -> {
            org.setStatus("ACTIVE");
            org.setActive(true);
            tenantRepo.save(org);
        });

        try {
            String schema = provisioningService.toSafeSchemaName(admin.getOrgId());
            jdbcTemplate.update(
                    "UPDATE " + schema + ".users SET password_hash = ?, email_verified = TRUE, status = 'ACTIVE' WHERE LOWER(email) = LOWER(?)",
                    encoded, admin.getEmail());
        } catch (Exception ignored) {
        }

        return ResponseEntity.ok(Map.of(
                "ok", true,
                "message", "Email verified and password set successfully. You can now sign in."
        ));
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(
            @RequestBody Map<String, Object> body,
            @RequestHeader(value = "X-Client-Platform", required = false) String clientPlatform,
            HttpServletRequest request) {
        String orgName = stringVal(body, "orgName");
        if (orgName.isEmpty()) {
            orgName = stringVal(body, "organizationName");
        }
        String firstName = stringVal(body, "firstName");
        String lastName = stringVal(body, "lastName");
        String fullName = stringVal(body, "fullName");
        if (fullName.isEmpty() && (!firstName.isEmpty() || !lastName.isEmpty())) {
            fullName = (firstName + " " + lastName).trim();
        }
        String email = stringVal(body, "email").toLowerCase();
        String phone = stringVal(body, "phone");
        if (phone.isEmpty()) {
            phone = stringVal(body, "phoneNo");
        }
        String address = stringVal(body, "address");
        if (address.isEmpty()) {
            address = stringVal(body, "addressLine");
        }
        String companySize = stringVal(body, "companySize");
        if (companySize.isEmpty()) {
            companySize = stringVal(body, "employeeRange");
        }
        String industry = stringVal(body, "industry");
        String password = body != null && body.get("password") != null ? body.get("password").toString() : "";
        String requestedPlan = stringVal(body, "planId");
        if (requestedPlan.isEmpty()) {
            requestedPlan = stringVal(body, "plan");
        }
        String plan = provisioningService.normalizePlan(requestedPlan);

        if (orgName.isEmpty() || fullName.isEmpty() || email.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Organization name, full name, and work email are required"));
        }
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Enter a valid work email address"));
        }
        if (!password.isEmpty()) {
            PasswordPolicyService.ValidationResult policyResult = passwordPolicyService.validatePassword(password);
            if (!policyResult.valid()) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(Map.of("error", policyResult.firstError(), "errors", policyResult.errors()));
            }
        } else {
            password = "Tmp@" + UUID.randomUUID().toString().substring(0, 8) + "9aB!";
        }
        if (userRepo.existsByEmailIgnoreCase(email)) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "An account with this email already exists"));
        }

        String orgId = toOrgSlug(orgName);
        if (tenantRepo.existsById(orgId) || tenantRepo.existsByOrgNameIgnoreCase(orgName)) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "Already created organization: " + orgName));
        }
        Instant now = Instant.now();

        TenantOrganization org = new TenantOrganization();
        org.setOrgId(orgId);
        org.setOrgName(orgName);
        org.setEmail(email);
        if (!phone.isEmpty()) {
            org.setPhoneNo(phone);
        }
        if (!address.isEmpty()) {
            org.setAddressLine(address);
        }
        if (!companySize.isEmpty()) {
            org.setEmployeeRange(companySize);
        }
        if (!industry.isEmpty()) {
            org.setIndustry(industry);
        }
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
        if (!phone.isEmpty()) {
            user.setPhoneNo(phone);
        }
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
        AppUser savedUser = userRepo.save(user);

        passwordHistoryService.recordPassword(savedUser.getId(), savedUser.getPasswordHash());
        emailService.sendActivationEmail(email, fullName, orgName, activationToken);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(createSessionAndBuildPayload(savedUser, false, clientPlatform, request));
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
    public ResponseEntity<?> forgotPassword(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        String email = stringVal(body, "email").toLowerCase();
        if (email.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Email is required"));
        }
        String clientIp = SecurityResponseMapper.extractClientIp(request);
        if (!passwordResetRateLimitService.isAllowed(email, clientIp)) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(Map.of("error", "Too many password reset requests. Please try again later."));
        }
        Optional<AppUser> userOpt = userRepo.findByEmailIgnoreCase(email);
        if (userOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "No account found for that email address"));
        }
        AppUser user = userOpt.get();
        String resetToken = UUID.randomUUID().toString();
        String resetCode = generateSixDigitCode();
        user.setResetToken(resetToken + "|" + resetCode);
        user.setResetTokenExpiresAt(Instant.now().plus(passwordResetExpirationHours, ChronoUnit.HOURS));
        userRepo.save(user);

        TenantOrganization tenant = tenantRepo.findByOrgId(user.getOrgId()).orElse(null);
        String orgName = tenant != null ? tenant.getOrgName() : user.getOrgId();
        emailService.sendPasswordResetEmail(user.getEmail(), user.getFullName(), orgName, resetToken, resetCode, passwordResetExpirationHours);

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("ok", true);
        resp.put("email", user.getEmail());
        resp.put("message", "Password reset instructions sent to " + user.getEmail());
        if (!emailService.isMailConfigured()) {
            resp.put("demoCode", resetCode);
        }
        return ResponseEntity.ok(resp);
    }

    @PostMapping("/verify-reset-token")
    public ResponseEntity<?> verifyResetToken(@RequestBody Map<String, Object> body) {
        String token = stringVal(body, "token");
        if (token.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("valid", false, "error", "Token is required"));
        }
        Optional<AppUser> userOpt = findUserByResetTokenOrCode(null, token);
        if (userOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("valid", false, "error", "Invalid or expired reset token"));
        }
        return ResponseEntity.ok(Map.of("valid", true, "email", userOpt.get().getEmail()));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        String email = stringVal(body, "email").toLowerCase();
        String code = stringVal(body, "code");
        String token = stringVal(body, "token");
        String tokenOrCode = !token.isEmpty() ? token : code;
        String newPassword = body != null && body.get("newPassword") != null ? body.get("newPassword").toString() : "";

        if (tokenOrCode.isEmpty() || newPassword.isEmpty() || (email.isEmpty() && token.isEmpty())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Verification token/code and new password are required"));
        }

        Optional<AppUser> userOpt = findUserByResetTokenOrCode(email.isEmpty() ? null : email, tokenOrCode);
        if (userOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Invalid or expired reset token/code"));
        }

        PasswordPolicyService.ValidationResult policyResult = passwordPolicyService.validatePassword(newPassword);
        if (!policyResult.valid()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", policyResult.firstError(), "errors", policyResult.errors()));
        }

        AppUser user = userOpt.get();
        if (passwordHistoryService.isPasswordReused(user.getId(), newPassword)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Cannot reuse any of your last " + passwordHistoryService.getHistoryLimit() + " passwords"));
        }

        String encoded = passwordEncoder.encode(newPassword);
        user.setPasswordHash(encoded);
        user.setPasswordUpdatedAt(Instant.now());
        user.setResetToken(null);
        user.setResetTokenExpiresAt(null);
        userRepo.save(user);

        passwordHistoryService.recordPassword(user.getId(), encoded);
        emailService.sendPasswordChangedEmail(user.getEmail(), user.getFullName());

        String rateKey = rateLimitService.buildKey(user.getEmail(), SecurityResponseMapper.extractClientIp(request));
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

        PasswordPolicyService.ValidationResult policyResult = passwordPolicyService.validatePassword(newPassword);
        if (!policyResult.valid()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", policyResult.firstError(), "errors", policyResult.errors()));
        }
        if (passwordHistoryService.isPasswordReused(user.getId(), newPassword)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Cannot reuse any of your last " + passwordHistoryService.getHistoryLimit() + " passwords"));
        }

        String encoded = passwordEncoder.encode(newPassword);
        user.setPasswordHash(encoded);
        user.setPasswordUpdatedAt(Instant.now());
        userRepo.save(user);

        passwordHistoryService.recordPassword(user.getId(), encoded);
        emailService.sendPasswordChangedEmail(user.getEmail(), user.getFullName());

        return ResponseEntity.ok(Map.of("ok", true, "message", "Password updated successfully"));
    }

    @PostMapping({"/logout", "/signout"})
    public ResponseEntity<?> logout(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            HttpServletRequest request) {
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            try {
                Claims claims = jwtService.parseClaims(authHeader.substring(7).trim());
                String jti = claims.getId();
                String email = claims.getSubject();
                String orgId = claims.get("orgId", String.class);
                Instant expiresAt = claims.getExpiration() != null ? claims.getExpiration().toInstant() : Instant.now().plusSeconds(3600);
                if (jti != null) {
                    tokenBlacklistService.blacklistToken(jti, email, orgId, expiresAt, "LOGOUT");
                }
                String sessionId = claims.get("sessionId", String.class);
                if (sessionId != null) {
                    sessionRepo.findBySessionId(sessionId).ifPresent(session -> {
                        session.setStatus("REVOKED");
                        sessionRepo.save(session);
                    });
                }
                loginHistoryService.recordEvent(null, email, orgId, "LOGOUT", request, null);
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

    private Optional<AppUser> findUserByResetTokenOrCode(String email, String tokenOrCode) {
        if (tokenOrCode == null || tokenOrCode.isBlank()) {
            return Optional.empty();
        }
        String candidate = tokenOrCode.trim();
        Optional<AppUser> userOpt = (email != null && !email.isBlank())
                ? userRepo.findByEmailIgnoreCase(email.trim().toLowerCase())
                : userRepo.findAll().stream()
                        .filter(u -> u.getResetToken() != null && matchesStoredResetToken(u.getResetToken(), candidate))
                        .findFirst();

        if (userOpt.isEmpty()) {
            return Optional.empty();
        }
        AppUser user = userOpt.get();
        if (user.getResetToken() == null
                || user.getResetTokenExpiresAt() == null
                || user.getResetTokenExpiresAt().isBefore(Instant.now())) {
            return Optional.empty();
        }
        return matchesStoredResetToken(user.getResetToken(), candidate) ? Optional.of(user) : Optional.empty();
    }

    private static boolean matchesStoredResetToken(String stored, String candidate) {
        if (stored == null || candidate == null) return false;
        if (stored.equals(candidate)) return true;
        int sep = stored.indexOf('|');
        if (sep > 0) {
            String tokenPart = stored.substring(0, sep);
            String codePart = stored.substring(sep + 1);
            return tokenPart.equals(candidate) || codePart.equals(candidate);
        }
        return false;
    }

    private Map<String, Object> createSessionAndBuildPayload(
            AppUser user,
            boolean rememberMe,
            String clientPlatform,
            HttpServletRequest request) {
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

        String platform = (clientPlatform != null && !clientPlatform.isBlank()) ? clientPlatform.trim() : "WEB";
        String token = jwtService.generateAccessToken(user, sessionId, rememberMe, platform);
        String refreshToken = jwtService.generateRefreshToken(user, sessionId, rememberMe, platform);
        TenantOrganization tenant = tenantRepo.findByOrgId(user.getOrgId()).orElse(null);
        List<OrganizationFeatureConfig> features = featureRepo.findByOrgIdOrderByFeatureCodeAsc(user.getOrgId());

        Map<String, Object> payload = SecurityResponseMapper.toLoginPayload(
                token, refreshToken, sessionId, expiresAt, user, tenant, features);
        payload.put("permissions", rbacAuthorityService.resolvePermissionCodes(user.getOrgId(), user.getRole()));
        payload.put("menus", rbacAuthorityService.getMenuPermissionsForRole(user.getOrgId(), user.getRole()));
        return payload;
    }

    private void insertTenantUser(
            String orgId,
            String email,
            String passwordHash,
            String firstName,
            String lastName,
            String fullName,
            String phone,
            String role,
            boolean emailVerified) {
        try {
            String schema = provisioningService.toSafeSchemaName(orgId);
            jdbcTemplate.update(
                    "INSERT INTO " + schema + ".users " +
                    "(username, email, password_hash, first_name, last_name, full_name, phone, role, login_access, status, email_verified, is_active) " +
                    "SELECT ?, ?, ?, ?, ?, ?, ?, ?, 'yes', ?, ?, TRUE " +
                    "WHERE NOT EXISTS (SELECT 1 FROM " + schema + ".users WHERE LOWER(email) = LOWER(?))",
                    email, email, passwordHash, firstName, lastName, fullName,
                    (phone != null && !phone.isBlank()) ? phone : null,
                    role, emailVerified ? "ACTIVE" : "PENDING_VERIFICATION", emailVerified, email);
        } catch (Exception ignored) {
        }
    }

    private static String generateSixDigitCode() {
        return String.format("%06d", SECURE_RANDOM.nextInt(1_000_000));
    }

    private AppUser requireCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth.getName() == null) {
            return null;
        }
        return userRepo.findByEmailIgnoreCase(auth.getName()).orElse(null);
    }

    private String toOrgSlug(String orgName) {
        String slug = orgName.trim().toUpperCase()
                .replaceAll("[^A-Z0-9]+", "_")
                .replaceAll("^_+|_+$", "");
        if (slug.length() > 40) {
            slug = slug.substring(0, 40).replaceAll("_+$", "");
        }
        return slug.isEmpty() ? "TENANT" : slug;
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
