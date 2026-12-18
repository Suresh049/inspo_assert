package com.stanbic.botswana.assetmonitor.platform.repository;

import com.stanbic.botswana.assetmonitor.platform.config.MultiTenantDslContextFactory;
import com.stanbic.botswana.assetmonitor.platform.model.OrganizationFeatureConfig;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Repository
public class OrganizationFeatureConfigRepository {

    private static final org.jooq.Table<?> TBL = table("public.organization_feature_configs");
    private final MultiTenantDslContextFactory dslFactory;

    public OrganizationFeatureConfigRepository(MultiTenantDslContextFactory dslFactory) {
        this.dslFactory = dslFactory;
    }

    private DSLContext dsl() {
        return dslFactory.getPlatformContext();
    }

    public OrganizationFeatureConfig save(OrganizationFeatureConfig c) {
        if (c.getId() == null) {
            Record rec = dsl().insertInto(TBL)
                    .columns(field("org_id"), field("feature_code"), field("enabled"),
                            field("config_json"), field("updated_at"))
                    .values(c.getOrgId(), c.getFeatureCode(), c.isEnabled(),
                            c.getConfigJson(), PlatformJooqHelper.toTimestamp(c.getUpdatedAt()))
                    .returningResult(field("id", Long.class))
                    .fetchOne();
            if (rec != null) {
                c.setId(rec.get(0, Long.class));
            }
        } else {
            dsl().update(TBL)
                    .set(field("org_id"), c.getOrgId())
                    .set(field("feature_code"), c.getFeatureCode())
                    .set(field("enabled"), c.isEnabled())
                    .set(field("config_json"), c.getConfigJson())
                    .set(field("updated_at"), PlatformJooqHelper.toTimestamp(c.getUpdatedAt()))
                    .where(field("id").eq(c.getId()))
                    .execute();
        }
        return c;
    }

    public List<OrganizationFeatureConfig> findByOrgIdOrderByFeatureCodeAsc(String orgId) {
        return dsl().selectFrom(TBL)
                .where(field("org_id").eq(orgId))
                .orderBy(field("feature_code").asc())
                .fetch(this::map);
    }

    public Optional<OrganizationFeatureConfig> findByOrgIdAndFeatureCode(String orgId, String featureCode) {
        return dsl().selectFrom(TBL)
                .where(field("org_id").eq(orgId).and(field("feature_code").eq(featureCode)))
                .fetchOptional(this::map);
    }

    private OrganizationFeatureConfig map(Record r) {
        OrganizationFeatureConfig c = new OrganizationFeatureConfig();
        c.setId(PlatformJooqHelper.toLong(r, "id"));
        c.setOrgId(PlatformJooqHelper.str(r, "org_id"));
        c.setFeatureCode(PlatformJooqHelper.str(r, "feature_code"));
        c.setEnabled(PlatformJooqHelper.toBool(r, "enabled"));
        c.setConfigJson(PlatformJooqHelper.str(r, "config_json"));
        c.setUpdatedAt(PlatformJooqHelper.toInstant(r, "updated_at"));
        return c;
    }
}
