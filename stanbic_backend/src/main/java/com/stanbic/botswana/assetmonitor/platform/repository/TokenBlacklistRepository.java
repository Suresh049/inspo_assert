package com.stanbic.botswana.assetmonitor.platform.repository;

import com.stanbic.botswana.assetmonitor.platform.config.MultiTenantDslContextFactory;
import com.stanbic.botswana.assetmonitor.platform.model.TokenBlacklist;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.stereotype.Repository;

import java.util.Optional;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Repository
public class TokenBlacklistRepository {

    private static final org.jooq.Table<?> TBL = table("public.token_blacklist");
    private final MultiTenantDslContextFactory dslFactory;

    public TokenBlacklistRepository(MultiTenantDslContextFactory dslFactory) {
        this.dslFactory = dslFactory;
    }

    private DSLContext dsl() {
        return dslFactory.getPlatformContext();
    }

    public TokenBlacklist save(TokenBlacklist tb) {
        if (tb.getId() == null) {
            Record rec = dsl().insertInto(TBL)
                    .columns(field("jti"), field("email"), field("org_id"), field("expires_at"),
                            field("reason"), field("revoked_at"), field("active"))
                    .values(tb.getJti(), tb.getEmail(), tb.getOrgId(),
                            PlatformJooqHelper.toTimestamp(tb.getExpiresAt()), tb.getReason(),
                            PlatformJooqHelper.toTimestamp(tb.getRevokedAt()), tb.isActive())
                    .returningResult(field("id", Long.class))
                    .fetchOne();
            if (rec != null) {
                tb.setId(rec.get(0, Long.class));
            }
        }
        return tb;
    }

    public Optional<TokenBlacklist> findByJti(String jti) {
        return dsl().selectFrom(TBL).where(field("jti").eq(jti)).fetchOptional(this::map);
    }

    private TokenBlacklist map(Record r) {
        TokenBlacklist tb = new TokenBlacklist();
        tb.setId(PlatformJooqHelper.toLong(r, "id"));
        tb.setJti(PlatformJooqHelper.str(r, "jti"));
        tb.setEmail(PlatformJooqHelper.str(r, "email"));
        tb.setOrgId(PlatformJooqHelper.str(r, "org_id"));
        tb.setExpiresAt(PlatformJooqHelper.toInstant(r, "expires_at"));
        tb.setReason(PlatformJooqHelper.str(r, "reason"));
        tb.setRevokedAt(PlatformJooqHelper.toInstant(r, "revoked_at"));
        tb.setActive(PlatformJooqHelper.toBool(r, "active"));
        return tb;
    }
}
