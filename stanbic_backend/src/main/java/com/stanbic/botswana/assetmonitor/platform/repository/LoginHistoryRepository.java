package com.stanbic.botswana.assetmonitor.platform.repository;

import com.stanbic.botswana.assetmonitor.platform.config.MultiTenantDslContextFactory;
import com.stanbic.botswana.assetmonitor.platform.model.LoginHistory;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.stereotype.Repository;

import java.util.List;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.lower;
import static org.jooq.impl.DSL.table;

@Repository
public class LoginHistoryRepository {

    private static final org.jooq.Table<?> TBL = table("public.login_history");
    private final MultiTenantDslContextFactory dslFactory;

    public LoginHistoryRepository(MultiTenantDslContextFactory dslFactory) {
        this.dslFactory = dslFactory;
    }

    private DSLContext dsl() {
        return dslFactory.getPlatformContext();
    }

    public LoginHistory save(LoginHistory lh) {
        if (lh.getId() == null) {
            Record rec = dsl().insertInto(TBL)
                    .columns(field("user_id"), field("org_id"), field("email"), field("event_type"),
                            field("ip_address"), field("user_agent"), field("failure_reason"), field("created_at"))
                    .values(lh.getUserId(), lh.getOrgId(), lh.getEmail(), lh.getEventType(),
                            lh.getIpAddress(), lh.getUserAgent(), lh.getFailureReason(),
                            PlatformJooqHelper.toTimestamp(lh.getCreatedAt()))
                    .returningResult(field("id", Long.class))
                    .fetchOne();
            if (rec != null) {
                lh.setId(rec.get(0, Long.class));
            }
        }
        return lh;
    }

    public List<LoginHistory> findTop50ByOrgIdOrderByCreatedAtDesc(String orgId) {
        return dsl().selectFrom(TBL)
                .where(field("org_id").eq(orgId))
                .orderBy(field("created_at").desc())
                .limit(50)
                .fetch(this::map);
    }

    public List<LoginHistory> findTop50ByEmailIgnoreCaseOrderByCreatedAtDesc(String email) {
        if (email == null) return List.of();
        return dsl().selectFrom(TBL)
                .where(lower(field("email", String.class)).eq(email.trim().toLowerCase()))
                .orderBy(field("created_at").desc())
                .limit(50)
                .fetch(this::map);
    }

    private LoginHistory map(Record r) {
        LoginHistory lh = new LoginHistory();
        lh.setId(PlatformJooqHelper.toLong(r, "id"));
        lh.setUserId(PlatformJooqHelper.toLong(r, "user_id"));
        lh.setOrgId(PlatformJooqHelper.str(r, "org_id"));
        lh.setEmail(PlatformJooqHelper.str(r, "email"));
        lh.setEventType(PlatformJooqHelper.str(r, "event_type"));
        lh.setIpAddress(PlatformJooqHelper.str(r, "ip_address"));
        lh.setUserAgent(PlatformJooqHelper.str(r, "user_agent"));
        lh.setFailureReason(PlatformJooqHelper.str(r, "failure_reason"));
        lh.setCreatedAt(PlatformJooqHelper.toInstant(r, "created_at"));
        return lh;
    }
}
