package com.stanbic.botswana.assetmonitor.platform.repository;

import com.stanbic.botswana.assetmonitor.platform.config.MultiTenantDslContextFactory;
import com.stanbic.botswana.assetmonitor.platform.model.AppUser;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.lower;
import static org.jooq.impl.DSL.table;

@Repository
public class AppUserRepository {

    private static final org.jooq.Table<?> TBL = table("public.app_users");
    private final MultiTenantDslContextFactory dslFactory;

    public AppUserRepository(MultiTenantDslContextFactory dslFactory) {
        this.dslFactory = dslFactory;
    }

    private DSLContext dsl() {
        return dslFactory.getPlatformContext();
    }

    public AppUser save(AppUser u) {
        if (u.getInitials() == null || u.getInitials().isBlank()) {
            u.setInitials(AppUser.computeInitials(u.getFullName()));
        }
        if (u.getId() == null) {
            Record rec = dsl().insertInto(TBL)
                    .columns(field("org_id"), field("email"), field("password_hash"), field("full_name"),
                            field("initials"), field("phone_no"), field("department"), field("role"),
                            field("mfa_enabled"), field("active"), field("language"), field("date_format"),
                            field("timezone"), field("last_login_at"), field("password_updated_at"),
                            field("email_verified"), field("activation_token"), field("activation_token_expires_at"),
                            field("reset_token"), field("reset_token_expires_at"), field("mfa_otp_code"), field("mfa_otp_expires_at"))
                    .values(u.getOrgId(), u.getEmail(), u.getPasswordHash(), u.getFullName(),
                            u.getInitials(), u.getPhoneNo(), u.getDepartment(), u.getRole(),
                            u.isMfaEnabled(), u.isActive(), u.getLanguage(), u.getDateFormat(),
                            u.getTimezone(), PlatformJooqHelper.toTimestamp(u.getLastLoginAt()),
                            PlatformJooqHelper.toTimestamp(u.getPasswordUpdatedAt()), u.isEmailVerified(),
                            u.getActivationToken(), PlatformJooqHelper.toTimestamp(u.getActivationTokenExpiresAt()),
                            u.getResetToken(), PlatformJooqHelper.toTimestamp(u.getResetTokenExpiresAt()),
                            u.getMfaOtpCode(), PlatformJooqHelper.toTimestamp(u.getMfaOtpExpiresAt()))
                    .returningResult(field("id", Long.class))
                    .fetchOne();
            if (rec != null) {
                u.setId(rec.get(0, Long.class));
            }
        } else {
            dsl().update(TBL)
                    .set(field("org_id"), u.getOrgId())
                    .set(field("email"), u.getEmail())
                    .set(field("password_hash"), u.getPasswordHash())
                    .set(field("full_name"), u.getFullName())
                    .set(field("initials"), u.getInitials())
                    .set(field("phone_no"), u.getPhoneNo())
                    .set(field("department"), u.getDepartment())
                    .set(field("role"), u.getRole())
                    .set(field("mfa_enabled"), u.isMfaEnabled())
                    .set(field("active"), u.isActive())
                    .set(field("language"), u.getLanguage())
                    .set(field("date_format"), u.getDateFormat())
                    .set(field("timezone"), u.getTimezone())
                    .set(field("last_login_at"), PlatformJooqHelper.toTimestamp(u.getLastLoginAt()))
                    .set(field("password_updated_at"), PlatformJooqHelper.toTimestamp(u.getPasswordUpdatedAt()))
                    .set(field("email_verified"), u.isEmailVerified())
                    .set(field("activation_token"), u.getActivationToken())
                    .set(field("activation_token_expires_at"), PlatformJooqHelper.toTimestamp(u.getActivationTokenExpiresAt()))
                    .set(field("reset_token"), u.getResetToken())
                    .set(field("reset_token_expires_at"), PlatformJooqHelper.toTimestamp(u.getResetTokenExpiresAt()))
                    .set(field("mfa_otp_code"), u.getMfaOtpCode())
                    .set(field("mfa_otp_expires_at"), PlatformJooqHelper.toTimestamp(u.getMfaOtpExpiresAt()))
                    .where(field("id").eq(u.getId()))
                    .execute();
        }
        return u;
    }

    public Optional<AppUser> findById(Long id) {
        if (id == null) return Optional.empty();
        return dsl().selectFrom(TBL).where(field("id").eq(id)).fetchOptional(this::map);
    }

    public Optional<AppUser> findByEmailIgnoreCase(String email) {
        if (email == null) return Optional.empty();
        return dsl().selectFrom(TBL)
                .where(lower(field("email", String.class)).eq(email.trim().toLowerCase()))
                .fetchOptional(this::map);
    }

    public Optional<AppUser> findByActivationToken(String activationToken) {
        return dsl().selectFrom(TBL).where(field("activation_token").eq(activationToken)).fetchOptional(this::map);
    }

    public Optional<AppUser> findByResetToken(String resetToken) {
        return dsl().selectFrom(TBL).where(field("reset_token").eq(resetToken)).fetchOptional(this::map);
    }

    public boolean existsByEmailIgnoreCase(String email) {
        if (email == null) return false;
        Integer cnt = dsl().selectCount().from(TBL)
                .where(lower(field("email", String.class)).eq(email.trim().toLowerCase()))
                .fetchOne(0, Integer.class);
        return cnt != null && cnt > 0;
    }

    public List<AppUser> findByOrgIdOrderByFullNameAsc(String orgId) {
        return dsl().selectFrom(TBL)
                .where(field("org_id").eq(orgId))
                .orderBy(field("full_name").asc())
                .fetch(this::map);
    }

    public List<AppUser> findAll() {
        return dsl().selectFrom(TBL).orderBy(field("id").asc()).fetch(this::map);
    }

    public List<AppUser> findAllByOrderByOrgIdAscFullNameAsc() {
        return dsl().selectFrom(TBL)
                .orderBy(field("org_id").asc(), field("full_name").asc())
                .fetch(this::map);
    }

    private AppUser map(Record r) {
        AppUser u = new AppUser();
        u.setId(PlatformJooqHelper.toLong(r, "id"));
        u.setOrgId(PlatformJooqHelper.str(r, "org_id"));
        u.setEmail(PlatformJooqHelper.str(r, "email"));
        u.setPasswordHash(PlatformJooqHelper.str(r, "password_hash"));
        u.setFullName(PlatformJooqHelper.str(r, "full_name"));
        u.setInitials(PlatformJooqHelper.str(r, "initials"));
        u.setPhoneNo(PlatformJooqHelper.str(r, "phone_no"));
        u.setDepartment(PlatformJooqHelper.str(r, "department"));
        u.setRole(PlatformJooqHelper.str(r, "role"));
        u.setMfaEnabled(PlatformJooqHelper.toBool(r, "mfa_enabled"));
        u.setActive(PlatformJooqHelper.toBool(r, "active"));
        u.setLanguage(PlatformJooqHelper.str(r, "language"));
        u.setDateFormat(PlatformJooqHelper.str(r, "date_format"));
        u.setTimezone(PlatformJooqHelper.str(r, "timezone"));
        u.setLastLoginAt(PlatformJooqHelper.toInstant(r, "last_login_at"));
        u.setPasswordUpdatedAt(PlatformJooqHelper.toInstant(r, "password_updated_at"));
        u.setEmailVerified(PlatformJooqHelper.toBool(r, "email_verified"));
        u.setActivationToken(PlatformJooqHelper.str(r, "activation_token"));
        u.setActivationTokenExpiresAt(PlatformJooqHelper.toInstant(r, "activation_token_expires_at"));
        u.setResetToken(PlatformJooqHelper.str(r, "reset_token"));
        u.setResetTokenExpiresAt(PlatformJooqHelper.toInstant(r, "reset_token_expires_at"));
        u.setMfaOtpCode(PlatformJooqHelper.str(r, "mfa_otp_code"));
        u.setMfaOtpExpiresAt(PlatformJooqHelper.toInstant(r, "mfa_otp_expires_at"));
        return u;
    }
}
