package com.stanbic.botswana.assetmonitor.platform.repository;

import com.stanbic.botswana.assetmonitor.platform.config.MultiTenantDslContextFactory;
import com.stanbic.botswana.assetmonitor.platform.model.AdminUser;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.lower;
import static org.jooq.impl.DSL.table;

@Repository
public class AdminUserRepository {

    private static final org.jooq.Table<?> TBL = table("public.admin_users");
    private final MultiTenantDslContextFactory dslFactory;

    public AdminUserRepository(MultiTenantDslContextFactory dslFactory) {
        this.dslFactory = dslFactory;
    }

    private DSLContext dsl() {
        return dslFactory.getPlatformContext();
    }

    public AdminUser save(AdminUser a) {
        Instant now = Instant.now();
        if (a.getCreatedAt() == null) a.setCreatedAt(now);
        a.setUpdatedAt(now);
        if (a.getFullName() == null || a.getFullName().isBlank()) {
            a.setFullName(((a.getFirstName() != null ? a.getFirstName() : "") + " " + (a.getLastName() != null ? a.getLastName() : "")).trim());
        }
        if (a.getId() == null) {
            Record rec = dsl().insertInto(TBL)
                    .columns(field("org_id"), field("username"), field("email"), field("password_hash"),
                            field("first_name"), field("last_name"), field("full_name"), field("phone"),
                            field("role"), field("status"), field("email_verified"), field("email_verification_token"),
                            field("email_verification_expires"), field("password_change_required"),
                            field("agree_to_terms"), field("failed_login_attempts"), field("account_locked_until"),
                            field("mfa_enabled"), field("active"), field("last_login_at"), field("created_at"), field("updated_at"))
                    .values(a.getOrgId(), a.getUsername(), a.getEmail(), a.getPasswordHash(),
                            a.getFirstName(), a.getLastName(), a.getFullName(), a.getPhone(),
                            a.getRole(), a.getStatus(), a.isEmailVerified(), a.getEmailVerificationToken(),
                            PlatformJooqHelper.toTimestamp(a.getEmailVerificationExpires()), a.isPasswordChangeRequired(),
                            a.isAgreeToTerms(), a.getFailedLoginAttempts(), PlatformJooqHelper.toTimestamp(a.getAccountLockedUntil()),
                            a.isMfaEnabled(), a.isActive(), PlatformJooqHelper.toTimestamp(a.getLastLoginAt()),
                            PlatformJooqHelper.toTimestamp(a.getCreatedAt()), PlatformJooqHelper.toTimestamp(a.getUpdatedAt()))
                    .returningResult(field("id", Long.class))
                    .fetchOne();
            if (rec != null) {
                a.setId(rec.get(0, Long.class));
            }
        } else {
            dsl().update(TBL)
                    .set(field("org_id"), a.getOrgId())
                    .set(field("username"), a.getUsername())
                    .set(field("email"), a.getEmail())
                    .set(field("password_hash"), a.getPasswordHash())
                    .set(field("first_name"), a.getFirstName())
                    .set(field("last_name"), a.getLastName())
                    .set(field("full_name"), a.getFullName())
                    .set(field("phone"), a.getPhone())
                    .set(field("role"), a.getRole())
                    .set(field("status"), a.getStatus())
                    .set(field("email_verified"), a.isEmailVerified())
                    .set(field("email_verification_token"), a.getEmailVerificationToken())
                    .set(field("email_verification_expires"), PlatformJooqHelper.toTimestamp(a.getEmailVerificationExpires()))
                    .set(field("password_change_required"), a.isPasswordChangeRequired())
                    .set(field("agree_to_terms"), a.isAgreeToTerms())
                    .set(field("failed_login_attempts"), a.getFailedLoginAttempts())
                    .set(field("account_locked_until"), PlatformJooqHelper.toTimestamp(a.getAccountLockedUntil()))
                    .set(field("mfa_enabled"), a.isMfaEnabled())
                    .set(field("active"), a.isActive())
                    .set(field("last_login_at"), PlatformJooqHelper.toTimestamp(a.getLastLoginAt()))
                    .set(field("updated_at"), PlatformJooqHelper.toTimestamp(a.getUpdatedAt()))
                    .where(field("id").eq(a.getId()))
                    .execute();
        }
        return a;
    }

    public Optional<AdminUser> findByEmailIgnoreCase(String email) {
        if (email == null) return Optional.empty();
        return dsl().selectFrom(TBL)
                .where(lower(field("email", String.class)).eq(email.trim().toLowerCase()))
                .fetchOptional(this::map);
    }

    public Optional<AdminUser> findByEmailVerificationToken(String token) {
        return dsl().selectFrom(TBL).where(field("email_verification_token").eq(token)).fetchOptional(this::map);
    }

    public boolean existsByEmailIgnoreCase(String email) {
        if (email == null) return false;
        Integer cnt = dsl().selectCount().from(TBL)
                .where(lower(field("email", String.class)).eq(email.trim().toLowerCase()))
                .fetchOne(0, Integer.class);
        return cnt != null && cnt > 0;
    }

    public List<AdminUser> findByOrgIdOrderByCreatedAtAsc(String orgId) {
        return dsl().selectFrom(TBL)
                .where(field("org_id").eq(orgId))
                .orderBy(field("created_at").asc())
                .fetch(this::map);
    }

    private AdminUser map(Record r) {
        AdminUser a = new AdminUser();
        a.setId(PlatformJooqHelper.toLong(r, "id"));
        a.setOrgId(PlatformJooqHelper.str(r, "org_id"));
        a.setUsername(PlatformJooqHelper.str(r, "username"));
        a.setEmail(PlatformJooqHelper.str(r, "email"));
        a.setPasswordHash(PlatformJooqHelper.str(r, "password_hash"));
        a.setFirstName(PlatformJooqHelper.str(r, "first_name"));
        a.setLastName(PlatformJooqHelper.str(r, "last_name"));
        a.setFullName(PlatformJooqHelper.str(r, "full_name"));
        a.setPhone(PlatformJooqHelper.str(r, "phone"));
        a.setRole(PlatformJooqHelper.str(r, "role"));
        a.setStatus(PlatformJooqHelper.str(r, "status"));
        a.setEmailVerified(PlatformJooqHelper.toBool(r, "email_verified"));
        a.setEmailVerificationToken(PlatformJooqHelper.str(r, "email_verification_token"));
        a.setEmailVerificationExpires(PlatformJooqHelper.toInstant(r, "email_verification_expires"));
        a.setPasswordChangeRequired(PlatformJooqHelper.toBool(r, "password_change_required"));
        a.setAgreeToTerms(PlatformJooqHelper.toBool(r, "agree_to_terms"));
        a.setFailedLoginAttempts(PlatformJooqHelper.toInt(r, "failed_login_attempts"));
        a.setAccountLockedUntil(PlatformJooqHelper.toInstant(r, "account_locked_until"));
        a.setMfaEnabled(PlatformJooqHelper.toBool(r, "mfa_enabled"));
        a.setActive(PlatformJooqHelper.toBool(r, "active"));
        a.setLastLoginAt(PlatformJooqHelper.toInstant(r, "last_login_at"));
        a.setCreatedAt(PlatformJooqHelper.toInstant(r, "created_at"));
        a.setUpdatedAt(PlatformJooqHelper.toInstant(r, "updated_at"));
        return a;
    }
}
