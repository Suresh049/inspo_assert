package com.stanbic.botswana.assetmonitor.platform.repository;

import com.stanbic.botswana.assetmonitor.platform.config.MultiTenantDslContextFactory;
import com.stanbic.botswana.assetmonitor.platform.model.UserSession;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Repository
public class UserSessionRepository {

    private static final org.jooq.Table<?> TBL = table("public.user_sessions");
    private final MultiTenantDslContextFactory dslFactory;

    public UserSessionRepository(MultiTenantDslContextFactory dslFactory) {
        this.dslFactory = dslFactory;
    }

    private DSLContext dsl() {
        return dslFactory.getPlatformContext();
    }

    public UserSession save(UserSession s) {
        int updated = dsl().update(TBL)
                .set(field("user_id"), s.getUserId())
                .set(field("org_id"), s.getOrgId())
                .set(field("email"), s.getEmail())
                .set(field("status"), s.getStatus())
                .set(field("ip_address"), s.getIpAddress())
                .set(field("user_agent"), s.getUserAgent())
                .set(field("created_at"), PlatformJooqHelper.toTimestamp(s.getCreatedAt()))
                .set(field("last_activity_at"), PlatformJooqHelper.toTimestamp(s.getLastActivityAt()))
                .set(field("expires_at"), PlatformJooqHelper.toTimestamp(s.getExpiresAt()))
                .where(field("session_id").eq(s.getSessionId()))
                .execute();
        if (updated == 0) {
            dsl().insertInto(TBL)
                    .columns(field("session_id"), field("user_id"), field("org_id"), field("email"),
                            field("status"), field("ip_address"), field("user_agent"),
                            field("created_at"), field("last_activity_at"), field("expires_at"))
                    .values(s.getSessionId(), s.getUserId(), s.getOrgId(), s.getEmail(),
                            s.getStatus(), s.getIpAddress(), s.getUserAgent(),
                            PlatformJooqHelper.toTimestamp(s.getCreatedAt()),
                            PlatformJooqHelper.toTimestamp(s.getLastActivityAt()),
                            PlatformJooqHelper.toTimestamp(s.getExpiresAt()))
                    .execute();
        }
        return s;
    }

    public List<UserSession> saveAll(Iterable<UserSession> items) {
        List<UserSession> res = new java.util.ArrayList<>();
        for (UserSession s : items) {
            res.add(save(s));
        }
        return res;
    }

    public Optional<UserSession> findBySessionId(String sessionId) {
        return dsl().selectFrom(TBL).where(field("session_id").eq(sessionId)).fetchOptional(this::map);
    }

    public List<UserSession> findByOrgIdOrderByCreatedAtDesc(String orgId) {
        return dsl().selectFrom(TBL)
                .where(field("org_id").eq(orgId))
                .orderBy(field("created_at").desc())
                .fetch(this::map);
    }

    public List<UserSession> findByUserIdOrderByCreatedAtDesc(Long userId) {
        return dsl().selectFrom(TBL)
                .where(field("user_id").eq(userId))
                .orderBy(field("created_at").desc())
                .fetch(this::map);
    }

    public List<UserSession> findByUserIdAndStatus(Long userId, String status) {
        return dsl().selectFrom(TBL)
                .where(field("user_id").eq(userId).and(field("status").eq(status)))
                .fetch(this::map);
    }

    private UserSession map(Record r) {
        UserSession s = new UserSession();
        s.setSessionId(PlatformJooqHelper.str(r, "session_id"));
        s.setUserId(PlatformJooqHelper.toLong(r, "user_id"));
        s.setOrgId(PlatformJooqHelper.str(r, "org_id"));
        s.setEmail(PlatformJooqHelper.str(r, "email"));
        s.setStatus(PlatformJooqHelper.str(r, "status"));
        s.setIpAddress(PlatformJooqHelper.str(r, "ip_address"));
        s.setUserAgent(PlatformJooqHelper.str(r, "user_agent"));
        s.setCreatedAt(PlatformJooqHelper.toInstant(r, "created_at"));
        s.setLastActivityAt(PlatformJooqHelper.toInstant(r, "last_activity_at"));
        s.setExpiresAt(PlatformJooqHelper.toInstant(r, "expires_at"));
        return s;
    }
}
