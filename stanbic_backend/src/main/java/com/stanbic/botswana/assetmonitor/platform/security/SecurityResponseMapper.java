package com.stanbic.botswana.assetmonitor.platform.security;

import com.stanbic.botswana.assetmonitor.platform.model.AppUser;
import com.stanbic.botswana.assetmonitor.platform.model.OrganizationFeatureConfig;
import com.stanbic.botswana.assetmonitor.platform.model.TenantOrganization;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class SecurityResponseMapper {

    public static final Set<String> VALID_ROLES = Set.of(
            "SYSTEM_ADMIN",
            "SECURITY_OPS",
            "AUDIT_OFFICER",
            "FACILITIES_MANAGER"
    );

    private SecurityResponseMapper() {
    }

    public static String roleLabel(String role) {
        if (role == null) {
            return "User";
        }
        return switch (role) {
            case "SYSTEM_ADMIN" -> "System Administrator";
            case "SECURITY_OPS" -> "Security Operations";
            case "AUDIT_OFFICER" -> "Internal Audit Officer";
            case "FACILITIES_MANAGER" -> "Facilities Manager";
            default -> role;
        };
    }

    public static Map<String, Object> toUserDto(AppUser user, TenantOrganization tenant) {
        Map<String, Object> dto = new LinkedHashMap<>();
        dto.put("id", user.getId());
        dto.put("orgId", user.getOrgId());
        dto.put("email", user.getEmail());
        dto.put("fullName", user.getFullName());
        dto.put("initials", user.getInitials() != null ? user.getInitials() : AppUser.computeInitials(user.getFullName()));
        dto.put("phoneNo", user.getPhoneNo());
        dto.put("department", user.getDepartment());
        dto.put("role", user.getRole());
        dto.put("roleLabel", roleLabel(user.getRole()));
        dto.put("orgName", tenant != null ? tenant.getOrgName() : "Stanbic Bank Botswana");
        dto.put("planId", tenant != null ? tenant.getPlan() : "ENTERPRISE");
        dto.put("mfaEnabled", user.isMfaEnabled());
        dto.put("active", user.isActive());
        dto.put("language", user.getLanguage());
        dto.put("dateFormat", user.getDateFormat());
        dto.put("timezone", user.getTimezone());
        dto.put("lastLoginAt", user.getLastLoginAt());
        dto.put("passwordUpdatedAt", user.getPasswordUpdatedAt());
        return dto;
    }

    public static Map<String, Object> toLoginPayload(
            String token,
            String refreshToken,
            String sessionId,
            Instant expiresAt,
            AppUser user,
            TenantOrganization tenant,
            List<OrganizationFeatureConfig> features) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("token", token);
        payload.put("refreshToken", refreshToken);
        payload.put("tokenType", "Bearer");
        payload.put("sessionId", sessionId);
        payload.put("expiresAt", expiresAt.toEpochMilli());
        payload.put("user", toUserDto(user, tenant));
        payload.put("tenant", tenant);
        payload.put("features", features);
        return payload;
    }

    public static String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            int comma = forwarded.indexOf(',');
            return (comma > 0 ? forwarded.substring(0, comma) : forwarded).trim();
        }
        return request.getRemoteAddr();
    }
}
