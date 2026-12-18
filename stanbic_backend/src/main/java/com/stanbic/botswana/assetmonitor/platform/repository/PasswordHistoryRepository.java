package com.stanbic.botswana.assetmonitor.platform.repository;

import com.stanbic.botswana.assetmonitor.platform.config.MultiTenantDslContextFactory;
import com.stanbic.botswana.assetmonitor.platform.model.PasswordHistory;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.stereotype.Repository;

import java.util.List;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Repository
public class PasswordHistoryRepository {

    private static final org.jooq.Table<?> TBL = table("public.password_history");
    private final MultiTenantDslContextFactory dslFactory;

    public PasswordHistoryRepository(MultiTenantDslContextFactory dslFactory) {
        this.dslFactory = dslFactory;
    }

    private DSLContext dsl() {
        return dslFactory.getPlatformContext();
    }

    public PasswordHistory save(PasswordHistory ph) {
        if (ph.getId() == null) {
            Record rec = dsl().insertInto(TBL)
                    .columns(field("user_id"), field("password_hash"), field("created_at"))
                    .values(ph.getUserId(), ph.getPasswordHash(), PlatformJooqHelper.toTimestamp(ph.getCreatedAt()))
                    .returningResult(field("id", Long.class))
                    .fetchOne();
            if (rec != null) {
                ph.setId(rec.get(0, Long.class));
            }
        }
        return ph;
    }

    public List<PasswordHistory> findByUserIdOrderByCreatedAtDesc(Long userId) {
        return dsl().selectFrom(TBL)
                .where(field("user_id").eq(userId))
                .orderBy(field("created_at").desc())
                .fetch(this::map);
    }

    private PasswordHistory map(Record r) {
        PasswordHistory ph = new PasswordHistory();
        ph.setId(PlatformJooqHelper.toLong(r, "id"));
        ph.setUserId(PlatformJooqHelper.toLong(r, "user_id"));
        ph.setPasswordHash(PlatformJooqHelper.str(r, "password_hash"));
        ph.setCreatedAt(PlatformJooqHelper.toInstant(r, "created_at"));
        return ph;
    }
}
