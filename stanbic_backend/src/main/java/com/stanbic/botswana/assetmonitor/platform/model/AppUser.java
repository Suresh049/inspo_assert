package com.stanbic.botswana.assetmonitor.platform.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "app_users")
public class AppUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 64)
    private String orgId;

    @Column(nullable = false, unique = true)
    private String email;

    @JsonIgnore
    @Column(nullable = false)
    private String passwordHash;

    @Column(nullable = false)
    private String fullName;

    private String initials;
    private String phoneNo;
    private String department;

    @Column(nullable = false)
    private String role; // SYSTEM_ADMIN, SECURITY_OPS, AUDIT_OFFICER, FACILITIES_MANAGER

    private boolean mfaEnabled = false;
    private boolean active = true;

    private String language = "en";
    private String dateFormat = "YYYY-MM-DD";
    private String timezone = "Africa/Gaborone";

    private Instant lastLoginAt;
    private Instant passwordUpdatedAt;

    @PrePersist
    public void prePersist() {
        if (passwordUpdatedAt == null) {
            passwordUpdatedAt = Instant.now();
        }
        if ((initials == null || initials.isBlank()) && fullName != null) {
            initials = computeInitials(fullName);
        }
    }

    public static String computeInitials(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            return "SA";
        }
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        }
        return ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getOrgId() { return orgId; }
    public void setOrgId(String orgId) { this.orgId = orgId; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getInitials() { return initials; }
    public void setInitials(String initials) { this.initials = initials; }

    public String getPhoneNo() { return phoneNo; }
    public void setPhoneNo(String phoneNo) { this.phoneNo = phoneNo; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public boolean isMfaEnabled() { return mfaEnabled; }
    public void setMfaEnabled(boolean mfaEnabled) { this.mfaEnabled = mfaEnabled; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }

    public String getDateFormat() { return dateFormat; }
    public void setDateFormat(String dateFormat) { this.dateFormat = dateFormat; }

    public String getTimezone() { return timezone; }
    public void setTimezone(String timezone) { this.timezone = timezone; }

    public Instant getLastLoginAt() { return lastLoginAt; }
    public void setLastLoginAt(Instant lastLoginAt) { this.lastLoginAt = lastLoginAt; }

    public Instant getPasswordUpdatedAt() { return passwordUpdatedAt; }
    public void setPasswordUpdatedAt(Instant passwordUpdatedAt) { this.passwordUpdatedAt = passwordUpdatedAt; }

    private boolean emailVerified = true;
    private String activationToken;
    private Instant activationTokenExpiresAt;
    private String resetToken;
    private Instant resetTokenExpiresAt;
    private String mfaOtpCode;
    private Instant mfaOtpExpiresAt;

    public boolean isEmailVerified() { return emailVerified; }
    public void setEmailVerified(boolean emailVerified) { this.emailVerified = emailVerified; }

    public String getActivationToken() { return activationToken; }
    public void setActivationToken(String activationToken) { this.activationToken = activationToken; }

    public Instant getActivationTokenExpiresAt() { return activationTokenExpiresAt; }
    public void setActivationTokenExpiresAt(Instant activationTokenExpiresAt) { this.activationTokenExpiresAt = activationTokenExpiresAt; }

    public String getResetToken() { return resetToken; }
    public void setResetToken(String resetToken) { this.resetToken = resetToken; }

    public Instant getResetTokenExpiresAt() { return resetTokenExpiresAt; }
    public void setResetTokenExpiresAt(Instant resetTokenExpiresAt) { this.resetTokenExpiresAt = resetTokenExpiresAt; }

    public String getMfaOtpCode() { return mfaOtpCode; }
    public void setMfaOtpCode(String mfaOtpCode) { this.mfaOtpCode = mfaOtpCode; }

    public Instant getMfaOtpExpiresAt() { return mfaOtpExpiresAt; }
    public void setMfaOtpExpiresAt(Instant mfaOtpExpiresAt) { this.mfaOtpExpiresAt = mfaOtpExpiresAt; }
}
