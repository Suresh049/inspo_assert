package com.stanbic.botswana.assetmonitor.platform.repository;

import com.stanbic.botswana.assetmonitor.platform.config.MultiTenantDslContextFactory;
import com.stanbic.botswana.assetmonitor.platform.model.TenantSchema;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Repository
public class TenantSchemaRepository {

    private static final org.jooq.Table<?> TBL = table("public.tenant_schemas");
    private final MultiTenantDslContextFactory dslFactory;

    public TenantSchemaRepository(MultiTenantDslContextFactory dslFactory) {
        this.dslFactory = dslFactory;
    }

    private DSLContext dsl() {
        return dslFactory.getPlatformContext();
    }

    public TenantSchema save(TenantSchema ts) {
        Instant now = Instant.now();
        if (ts.getCreatedAt() == null) ts.setCreatedAt(now);
        ts.setUpdatedAt(now);
        int updated = dsl().update(TBL)
                .set(field("schema_name"), ts.getSchemaName())
                .set(field("schema_status"), ts.getSchemaStatus())
                .set(field("is_active"), ts.isActive())
                .set(field("updated_at"), PlatformJooqHelper.toTimestamp(ts.getUpdatedAt()))
                .where(field("org_id").eq(ts.getOrgId()))
                .execute();
        if (updated == 0) {
            dsl().insertInto(TBL)
                    .columns(field("org_id"), field("schema_name"), field("schema_status"),
                            field("is_active"), field("created_at"), field("updated_at"))
                    .values(ts.getOrgId(), ts.getSchemaName(), ts.getSchemaStatus(),
                            ts.isActive(), PlatformJooqHelper.toTimestamp(ts.getCreatedAt()),
                            PlatformJooqHelper.toTimestamp(ts.getUpdatedAt()))
                    .execute();
        }
        return ts;
    }

    public Optional<TenantSchema> findById(String orgId) {
        if (orgId == null) return Optional.empty();
        return dsl().selectFrom(TBL).where(field("org_id").eq(orgId)).fetchOptional(this::map);
    }

    public Optional<TenantSchema> findBySchemaName(String schemaName) {
        return dsl().selectFrom(TBL).where(field("schema_name").eq(schemaName)).fetchOptional(this::map);
    }

    private TenantSchema map(Record r) {
        TenantSchema ts = new TenantSchema();
        ts.setOrgId(PlatformJooqHelper.str(r, "org_id"));
        ts.setSchemaName(PlatformJooqHelper.str(r, "schema_name"));
        ts.setSchemaStatus(PlatformJooqHelper.str(r, "schema_status"));
        ts.setActive(PlatformJooqHelper.toBool(r, "is_active"));
        ts.setCreatedAt(PlatformJooqHelper.toInstant(r, "created_at"));
        ts.setUpdatedAt(PlatformJooqHelper.toInstant(r, "updated_at"));
        return ts;
    }
}
