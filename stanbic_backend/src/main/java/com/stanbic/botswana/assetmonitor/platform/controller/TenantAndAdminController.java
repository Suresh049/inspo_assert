package com.stanbic.botswana.assetmonitor.platform.controller;

import com.stanbic.botswana.assetmonitor.platform.model.AppUser;
import com.stanbic.botswana.assetmonitor.platform.repository.AppUserRepository;
import com.stanbic.botswana.assetmonitor.platform.model.EmailLog;
import com.stanbic.botswana.assetmonitor.platform.repository.EmailLogRepository;
import com.stanbic.botswana.assetmonitor.platform.model.EmailTemplate;
import com.stanbic.botswana.assetmonitor.platform.repository.EmailTemplateRepository;
import com.stanbic.botswana.assetmonitor.platform.model.LoginHistory;
import com.stanbic.botswana.assetmonitor.platform.service.LoginHistoryService;
import com.stanbic.botswana.assetmonitor.platform.model.OrganizationFeatureConfig;
import com.stanbic.botswana.assetmonitor.platform.repository.OrganizationFeatureConfigRepository;
import com.stanbic.botswana.assetmonitor.platform.model.RetentionPolicy;
import com.stanbic.botswana.assetmonitor.platform.repository.RetentionPolicyRepository;
import com.stanbic.botswana.assetmonitor.platform.security.SecurityResponseMapper;
import com.stanbic.botswana.assetmonitor.platform.multitenancy.TenantContext;
import com.stanbic.botswana.assetmonitor.platform.model.TenantOrganization;
import com.stanbic.botswana.assetmonitor.platform.repository.TenantOrganizationRepository;
import com.stanbic.botswana.assetmonitor.platform.service.TenantProvisioningService;
import com.stanbic.botswana.assetmonitor.platform.model.UserSession;
import com.stanbic.botswana.assetmonitor.platform.repository.UserSessionRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@RestController
@RequestMapping("/api")
public class TenantAndAdminController {

    private final TenantOrganizationRepository tenantRepo;
    private final OrganizationFeatureConfigRepository featureRepo;
    private final RetentionPolicyRepository retentionRepo;
    private final TenantProvisioningService provisioningService;
    private final AppUserRepository userRepo;
    private final UserSessionRepository sessionRepo;
    private final PasswordEncoder passwordEncoder;
    private final LoginHistoryService loginHistoryService;
    private final EmailTemplateRepository emailTemplateRepo;
    private final EmailLogRepository emailLogRepo;
    private final int defaultTelemetryDays;
    private final int defaultAuditDays;

    public TenantAndAdminController(
            TenantOrganizationRepository tenantRepo,
            OrganizationFeatureConfigRepository featureRepo,
            RetentionPolicyRepository retentionRepo,
            TenantProvisioningService provisioningService,
            AppUserRepository userRepo,
            UserSessionRepository sessionRepo,
            PasswordEncoder passwordEncoder,
            LoginHistoryService loginHistoryService,
            EmailTemplateRepository emailTemplateRepo,
            EmailLogRepository emailLogRepo,
            @Value("${app.retention.telemetry-days:90}") int defaultTelemetryDays,
            @Value("${app.retention.audit-days:2555}") int defaultAuditDays) {
        this.tenantRepo = tenantRepo;
        this.featureRepo = featureRepo;
        this.retentionRepo = retentionRepo;
        this.provisioningService = provisioningService;
        this.userRepo = userRepo;
        this.sessionRepo = sessionRepo;
        this.passwordEncoder = passwordEncoder;
        this.loginHistoryService = loginHistoryService;
        this.emailTemplateRepo = emailTemplateRepo;
        this.emailLogRepo = emailLogRepo;
        this.defaultTelemetryDays = defaultTelemetryDays;
        this.defaultAuditDays = defaultAuditDays;
    }

    // --- Tenant Organization & Feature Config ---

    @GetMapping("/tenant/organization")
    public ResponseEntity<?> getCurrentOrganization() {
        String orgId = TenantContext.getCurrentTenant();
        Optional<TenantOrganization> org = tenantRepo.findByOrgId(orgId);
        if (org.isEmpty() && !TenantContext.DEFAULT_TENANT.equals(orgId)) {
            org = tenantRepo.findByOrgId(TenantContext.DEFAULT_TENANT);
        }
        return org.<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("error", "Tenant organization not found: " + orgId)));
    }

    @PutMapping("/tenant/organization")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public ResponseEntity<?> updateCurrentOrganization(@RequestBody Map<String, Object> body) {
        String orgId = TenantContext.getCurrentTenant();
        Optional<TenantOrganization> orgOpt = tenantRepo.findByOrgId(orgId);
        if (orgOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Tenant organization not found: " + orgId));
        }

        TenantOrganization org = orgOpt.get();
        if (body.containsKey("orgName") && nonBlank(body.get("orgName"))) {
            org.setOrgName(body.get("orgName").toString().trim());
        }
        if (body.containsKey("description")) org.setDescription(nullableString(body.get("description")));
        if (body.containsKey("email")) org.setEmail(nullableString(body.get("email")));
        if (body.containsKey("phoneNo")) org.setPhoneNo(nullableString(body.get("phoneNo")));
        if (body.containsKey("website")) org.setWebsite(nullableString(body.get("website")));
        if (body.containsKey("industry")) org.setIndustry(nullableString(body.get("industry")));
        if (body.containsKey("employeeRange")) org.setEmployeeRange(nullableString(body.get("employeeRange")));
        if (body.containsKey("currency") && nonBlank(body.get("currency"))) {
            org.setCurrency(body.get("currency").toString().trim());
        }
        if (body.containsKey("dateFormat") && nonBlank(body.get("dateFormat"))) {
            org.setDateFormat(body.get("dateFormat").toString().trim());
        }
        if (body.containsKey("timezone") && nonBlank(body.get("timezone"))) {
            org.setTimezone(body.get("timezone").toString().trim());
        }
        if (body.containsKey("addressLine")) org.setAddressLine(nullableString(body.get("addressLine")));
        if (body.containsKey("city")) org.setCity(nullableString(body.get("city")));
        if (body.containsKey("country") && nonBlank(body.get("country"))) {
            org.setCountry(body.get("country").toString().trim());
        }
        if (body.containsKey("plan") && nonBlank(body.get("plan"))) {
            String plan = provisioningService.normalizePlan(body.get("plan").toString());
            org.setPlan(plan);
            if ("TRIAL".equals(plan) && org.getTrialEndsAt() == null) {
                org.setTrialEndsAt(Instant.now().plus(14, ChronoUnit.DAYS));
            } else if (!"TRIAL".equals(plan)) {
                org.setTrialEndsAt(null);
            }
        }

        return ResponseEntity.ok(tenantRepo.save(org));
    }

    @GetMapping("/tenant/organizations")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public List<TenantOrganization> listOrganizations() {
        return tenantRepo.findAllByOrderByOrgNameAsc();
    }

    @PostMapping("/tenant/organizations")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public ResponseEntity<?> createOrganization(@RequestBody Map<String, Object> body) {
        String orgName = nullableString(body.get("orgName"));
        if (orgName == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "orgName is required"));
        }

        String orgId = nullableString(body.get("orgId"));
        if (orgId == null) {
            String slug = orgName.toUpperCase().replaceAll("[^A-Z0-9]+", "-").replaceAll("^-+|-+$", "");
            if (slug.length() > 14) slug = slug.substring(0, 14);
            if (slug.isEmpty()) slug = "TENANT";
            orgId = "ORG-" + slug + "-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase();
        } else {
            orgId = orgId.toUpperCase();
        }

        if (tenantRepo.existsById(orgId)) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "Organization ID already exists: " + orgId));
        }

        String plan = provisioningService.normalizePlan(nullableString(body.get("plan")));
        Instant now = Instant.now();

        TenantOrganization org = new TenantOrganization();
        org.setOrgId(orgId);
        org.setOrgName(orgName);
        org.setDescription(nullableString(body.get("description")));
        org.setEmail(nullableString(body.get("email")));
        org.setPhoneNo(nullableString(body.get("phoneNo")));
        org.setWebsite(nullableString(body.get("website")));
        org.setIndustry(nullableString(body.get("industry")));
        org.setEmployeeRange(nullableString(body.get("employeeRange")));
        org.setPlan(plan);
        org.setCurrency(nonBlank(body.get("currency")) ? body.get("currency").toString().trim() : "BWP");
        org.setDateFormat(nonBlank(body.get("dateFormat")) ? body.get("dateFormat").toString().trim() : "YYYY-MM-DD");
        org.setTimezone(nonBlank(body.get("timezone")) ? body.get("timezone").toString().trim() : "Africa/Gaborone");
        org.setAddressLine(nullableString(body.get("addressLine")));
        org.setCity(nullableString(body.get("city")));
        org.setCountry(nonBlank(body.get("country")) ? body.get("country").toString().trim() : "Botswana");
        org.setActive(true);
        org.setCreatedAt(now);
        if ("TRIAL".equals(plan)) {
            org.setTrialEndsAt(now.plus(14, ChronoUnit.DAYS));
        }

        TenantOrganization saved = tenantRepo.save(org);
        AppUser actor = getCurrentUser();
        provisioningService.provisionDefaultsForOrganization(orgId, plan, actor != null ? actor.getEmail() : "system");

        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @GetMapping("/tenant/features")
    public List<OrganizationFeatureConfig> getTenantFeatures() {
        String orgId = TenantContext.getCurrentTenant();
        return featureRepo.findByOrgIdOrderByFeatureCodeAsc(orgId);
    }

    @PostMapping("/tenant/features/toggle")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public ResponseEntity<?> toggleTenantFeature(@RequestBody Map<String, Object> body) {
        String featureCode = nullableString(body.get("featureCode"));
        if (featureCode == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "featureCode is required"));
        }
        String targetOrgId = nonBlank(body.get("orgId"))
                ? body.get("orgId").toString().trim()
                : TenantContext.getCurrentTenant();

        OrganizationFeatureConfig cfg = featureRepo.findByOrgIdAndFeatureCode(targetOrgId, featureCode)
                .orElseGet(() -> {
                    OrganizationFeatureConfig created = new OrganizationFeatureConfig();
                    created.setOrgId(targetOrgId);
                    created.setFeatureCode(featureCode);
                    created.setEnabled(false);
                    return created;
                });

        if (body.get("enabled") instanceof Boolean enabledVal) {
            cfg.setEnabled(enabledVal);
        } else {
            cfg.setEnabled(!cfg.isEnabled());
        }
        if (body.containsKey("configJson")) {
            cfg.setConfigJson(nullableString(body.get("configJson")));
        }
        cfg.setUpdatedAt(Instant.now());

        return ResponseEntity.ok(featureRepo.save(cfg));
    }

    // --- Security: Users, Sessions, Retention & MFA ---

    @GetMapping("/security/users")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public List<Map<String, Object>> listUsers() {
        String orgId = TenantContext.getCurrentTenant();
        TenantOrganization tenant = tenantRepo.findByOrgId(orgId).orElse(null);
        return userRepo.findByOrgIdOrderByFullNameAsc(orgId).stream()
                .map(u -> SecurityResponseMapper.toUserDto(u, tenant))
                .toList();
    }

    @PostMapping("/security/users")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public ResponseEntity<?> createUser(@RequestBody Map<String, Object> body) {
        String email = nullableString(body.get("email"));
        String fullName = nullableString(body.get("fullName"));
        String password = body.get("password") != null ? body.get("password").toString() : "";
        String role = nullableString(body.get("role"));
        if (role == null) role = "SECURITY_OPS";

        if (email == null || fullName == null || password.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "email, fullName, and password are required"));
        }
        email = email.toLowerCase();
        if (password.length() < 8) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Password must be at least 8 characters"));
        }
        if (!SecurityResponseMapper.VALID_ROLES.contains(role)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Invalid role: " + role));
        }
        if (userRepo.existsByEmailIgnoreCase(email)) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "An account with this email already exists"));
        }

        String orgId = nonBlank(body.get("orgId"))
                ? body.get("orgId").toString().trim()
                : TenantContext.getCurrentTenant();

        AppUser user = new AppUser();
        user.setOrgId(orgId);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setFullName(fullName);
        user.setInitials(AppUser.computeInitials(fullName));
        user.setPhoneNo(nullableString(body.get("phoneNo")));
        user.setDepartment(nullableString(body.get("department")));
        user.setRole(role);
        user.setMfaEnabled(Boolean.TRUE.equals(body.get("mfaEnabled")));
        user.setActive(body.get("active") instanceof Boolean act ? act : true);
        user.setLanguage("en");
        user.setDateFormat("YYYY-MM-DD");
        user.setTimezone("Africa/Gaborone");
        user.setPasswordUpdatedAt(Instant.now());

        AppUser saved = userRepo.save(user);
        TenantOrganization tenant = tenantRepo.findByOrgId(orgId).orElse(null);
        return ResponseEntity.status(HttpStatus.CREATED).body(SecurityResponseMapper.toUserDto(saved, tenant));
    }

    @PatchMapping("/security/users/{id}/role")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public ResponseEntity<?> updateUserRole(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        String role = nullableString(body.get("role"));
        if (role == null || !SecurityResponseMapper.VALID_ROLES.contains(role)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Valid role is required"));
        }
        Optional<AppUser> userOpt = userRepo.findById(id);
        if (userOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "User not found"));
        }
        AppUser user = userOpt.get();
        user.setRole(role);
        userRepo.save(user);
        TenantOrganization tenant = tenantRepo.findByOrgId(user.getOrgId()).orElse(null);
        return ResponseEntity.ok(SecurityResponseMapper.toUserDto(user, tenant));
    }

    @PatchMapping("/security/users/{id}/status")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public ResponseEntity<?> updateUserStatus(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        if (!(body.get("active") instanceof Boolean active)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Boolean 'active' field is required"));
        }
        Optional<AppUser> userOpt = userRepo.findById(id);
        if (userOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "User not found"));
        }
        AppUser user = userOpt.get();
        user.setActive(active);
        userRepo.save(user);

        if (!active) {
            List<UserSession> activeSessions = sessionRepo.findByUserIdAndStatus(user.getId(), "ACTIVE");
            for (UserSession session : activeSessions) {
                session.setStatus("REVOKED");
            }
            sessionRepo.saveAll(activeSessions);
        }

        TenantOrganization tenant = tenantRepo.findByOrgId(user.getOrgId()).orElse(null);
        return ResponseEntity.ok(SecurityResponseMapper.toUserDto(user, tenant));
    }

    @GetMapping("/security/sessions")
    public ResponseEntity<?> listSessions() {
        AppUser currentUser = getCurrentUser();
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"));
        }
        if ("SYSTEM_ADMIN".equals(currentUser.getRole())) {
            return ResponseEntity.ok(sessionRepo.findByOrgIdOrderByCreatedAtDesc(TenantContext.getCurrentTenant()));
        }
        return ResponseEntity.ok(sessionRepo.findByUserIdOrderByCreatedAtDesc(currentUser.getId()));
    }

    @DeleteMapping("/security/sessions/{sessionId}")
    public ResponseEntity<?> revokeSession(@PathVariable String sessionId) {
        AppUser currentUser = getCurrentUser();
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"));
        }
        Optional<UserSession> sessionOpt = sessionRepo.findBySessionId(sessionId);
        if (sessionOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Session not found"));
        }
        UserSession session = sessionOpt.get();
        boolean isAdmin = "SYSTEM_ADMIN".equals(currentUser.getRole());
        if (!isAdmin && !Objects.equals(session.getUserId(), currentUser.getId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Forbidden"));
        }
        session.setStatus("REVOKED");
        sessionRepo.save(session);
        return ResponseEntity.ok(Map.of("ok", true, "sessionId", sessionId, "status", "REVOKED"));
    }

    @GetMapping("/security/retention")
    public RetentionPolicy getRetentionPolicy() {
        String orgId = TenantContext.getCurrentTenant();
        return retentionRepo.findById(orgId).orElseGet(() -> {
            RetentionPolicy fallback = new RetentionPolicy();
            fallback.setOrgId(orgId);
            fallback.setTelemetryDays(defaultTelemetryDays);
            fallback.setAuditDays(defaultAuditDays);
            fallback.setUpdatedBy("system");
            fallback.setUpdatedAt(Instant.now());
            return fallback;
        });
    }

    @PutMapping("/security/retention")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public ResponseEntity<?> updateRetentionPolicy(@RequestBody Map<String, Object> body) {
        String orgId = TenantContext.getCurrentTenant();
        RetentionPolicy policy = retentionRepo.findById(orgId).orElseGet(() -> {
            RetentionPolicy p = new RetentionPolicy();
            p.setOrgId(orgId);
            p.setTelemetryDays(defaultTelemetryDays);
            p.setAuditDays(defaultAuditDays);
            return p;
        });

        if (body.get("telemetryDays") instanceof Number td) {
            int days = td.intValue();
            if (days < 1) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(Map.of("error", "telemetryDays must be at least 1"));
            }
            policy.setTelemetryDays(days);
        }
        if (body.get("auditDays") instanceof Number ad) {
            int days = ad.intValue();
            if (days < 1) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(Map.of("error", "auditDays must be at least 1"));
            }
            policy.setAuditDays(days);
        }

        AppUser currentUser = getCurrentUser();
        policy.setUpdatedBy(currentUser != null ? currentUser.getEmail() : "system");
        policy.setUpdatedAt(Instant.now());

        return ResponseEntity.ok(retentionRepo.save(policy));
    }

    @PostMapping("/security/mfa")
    public ResponseEntity<?> updateMfaSetting(@RequestBody Map<String, Object> body) {
        AppUser currentUser = getCurrentUser();
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"));
        }
        Boolean flag = null;
        if (body.get("mfaEnabled") instanceof Boolean b) {
            flag = b;
        } else if (body.get("enabled") instanceof Boolean b) {
            flag = b;
        }
        if (flag == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Boolean 'mfaEnabled' is required"));
        }
        currentUser.setMfaEnabled(flag);
        userRepo.save(currentUser);
        TenantOrganization tenant = tenantRepo.findByOrgId(currentUser.getOrgId()).orElse(null);
        return ResponseEntity.ok(Map.of(
                "ok", true,
                "mfaEnabled", currentUser.isMfaEnabled(),
                "user", SecurityResponseMapper.toUserDto(currentUser, tenant)
        ));
    }

    @GetMapping("/security/login-history")
    public List<LoginHistory> getLoginHistory() {
        String orgId = TenantContext.getCurrentTenant();
        return loginHistoryService.getByOrg(orgId);
    }

    @GetMapping("/security/email-templates")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public List<EmailTemplate> getEmailTemplates() {
        return emailTemplateRepo.findAllByOrderByTemplateNameAsc();
    }

    @GetMapping("/security/email-logs")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public List<EmailLog> getEmailLogs() {
        return emailLogRepo.findTop50ByOrderBySentAtDesc();
    }

    private AppUser getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth.getName() == null) {
            return null;
        }
        return userRepo.findByEmailIgnoreCase(auth.getName()).orElse(null);
    }

    private static boolean nonBlank(Object val) {
        return val != null && !val.toString().trim().isEmpty();
    }

    private static String nullableString(Object val) {
        if (val == null) return null;
        String s = val.toString().trim();
        return s.isEmpty() ? null : s;
    }
}
