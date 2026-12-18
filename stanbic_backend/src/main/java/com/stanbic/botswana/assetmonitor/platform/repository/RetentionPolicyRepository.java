package com.stanbic.botswana.assetmonitor.platform.repository;

import com.stanbic.botswana.assetmonitor.platform.config.MultiTenantDslContextFactory;
import com.stanbic.botswana.assetmonitor.platform.model.RetentionPolicy;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.stereotype.Repository;

import java.util.Optional;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Repository
public class RetentionPolicyRepository {

    private static final org.jooq.Table<?> TBL = table("public.retention_policies");
    private final MultiTenantDslContextFactory dslFactory;

    public RetentionPolicyRepository(MultiTenantDslContextFactory dslFactory) {
        this.dslFactory = dslFactory;
    }

    private DSLContext dsl() {
        return dslFactory.getPlatformContext();
    }

    public RetentionPolicy save(RetentionPolicy p) {
        int updated = dsl().update(TBL)
                .set(field("telemetry_days"), p.getTelemetryDays())
                .set(field("audit_days"), p.getAuditDays())
                .set(field("updated_by"), p.getUpdatedBy())
                .set(field("updated_at"), PlatformJooqHelper.toTimestamp(p.getUpdatedAt()))
                .where(field("org_id").eq(p.getOrgId()))
                .execute();
        if (updated == 0) {
            dsl().insertInto(TBL)
                    .columns(field("org_id"), field("telemetry_days"), field("audit_days"),
                            field("updated_by"), field("updated_at"))
                    .values(p.getOrgId(), p.getTelemetryDays(), p.getAuditDays(),
                            p.getUpdatedBy(), PlatformJooqHelper.toTimestamp(p.getUpdatedAt()))
                    .execute();
        }
        return p;
    }

    public boolean existsById(String orgId) {
        if (orgId == null) return false;
        Integer cnt = dsl().selectCount().from(TBL)
                .where(field("org_id").eq(orgId))
                .fetchOne(0, Integer.class);
        return cnt != null && cnt > 0;
    }

    public Optional<RetentionPolicy> findById(String orgId) {
        if (orgId == null) return Optional.empty();
        return dsl().selectFrom(TBL).where(field("org_id").eq(orgId)).fetchOptional(this::map);
    }

    private RetentionPolicy map(Record r) {
        RetentionPolicy p = new RetentionPolicy();
        p.setOrgId(PlatformJooqHelper.str(r, "org_id"));
        p.setTelemetryDays(PlatformJooqHelper.toInt(r, "telemetry_days"));
        p.setAuditDays(PlatformJooqHelper.toInt(r, "audit_days"));
        p.setUpdatedBy(PlatformJooqHelper.str(r, "updated_by"));
        p.setUpdatedAt(PlatformJooqHelper.toInstant(r, "updated_at"));
        return p;
    }
}
