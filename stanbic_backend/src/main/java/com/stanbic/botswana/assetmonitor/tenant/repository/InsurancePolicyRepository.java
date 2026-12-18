package com.stanbic.botswana.assetmonitor.tenant.repository;

import com.stanbic.botswana.assetmonitor.platform.config.MultiTenantDslContextFactory;
import com.stanbic.botswana.assetmonitor.tenant.model.InsurancePolicy;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Repository
public class InsurancePolicyRepository {

    private static final org.jooq.Table<?> TBL = table("insurance_policies");
    private final MultiTenantDslContextFactory dslFactory;

    public InsurancePolicyRepository(MultiTenantDslContextFactory dslFactory) {
        this.dslFactory = dslFactory;
    }

    private DSLContext dsl() {
        return dslFactory.getCurrentTenantContext();
    }

    public InsurancePolicy save(InsurancePolicy p) {
        if (p.getId() == null) {
            Record rec = dsl().insertInto(TBL)
                    .columns(field("org_id"), field("policy_number"), field("insurer_name"),
                            field("coverage_type"), field("asset_tag"), field("asset_name"),
                            field("insured_value_bwp"), field("premium_bwp"), field("status"),
                            field("start_date"), field("expiry_date"), field("created_at"))
                    .values(p.getOrgId(), p.getPolicyNumber(), p.getInsurerName(),
                            p.getCoverageType(), p.getAssetTag(), p.getAssetName(),
                            p.getInsuredValueBwp(), p.getPremiumBwp(), p.getStatus(),
                            JooqRecordHelper.toTimestamp(p.getStartDate()),
                            JooqRecordHelper.toTimestamp(p.getExpiryDate()),
                            JooqRecordHelper.toTimestamp(p.getCreatedAt()))
                    .returningResult(field("id", Long.class))
                    .fetchOne();
            if (rec != null) {
                p.setId(rec.get(0, Long.class));
            }
        } else {
            dsl().update(TBL)
                    .set(field("org_id"), p.getOrgId())
                    .set(field("policy_number"), p.getPolicyNumber())
                    .set(field("insurer_name"), p.getInsurerName())
                    .set(field("coverage_type"), p.getCoverageType())
                    .set(field("asset_tag"), p.getAssetTag())
                    .set(field("asset_name"), p.getAssetName())
                    .set(field("insured_value_bwp"), p.getInsuredValueBwp())
                    .set(field("premium_bwp"), p.getPremiumBwp())
                    .set(field("status"), p.getStatus())
                    .set(field("start_date"), JooqRecordHelper.toTimestamp(p.getStartDate()))
                    .set(field("expiry_date"), JooqRecordHelper.toTimestamp(p.getExpiryDate()))
                    .where(field("id").eq(p.getId()))
                    .execute();
        }
        return p;
    }

    public List<InsurancePolicy> findByOrgIdOrderByCreatedAtDesc(String orgId) {
        return dsl().selectFrom(TBL)
                .where(field("org_id").eq(orgId).or(field("org_id").isNull()))
                .orderBy(field("created_at").desc())
                .fetch(this::map);
    }

    public Optional<InsurancePolicy> findByIdAndOrgId(Long id, String orgId) {
        if (id == null) return Optional.empty();
        return dsl().selectFrom(TBL)
                .where(field("id").eq(id).and(field("org_id").eq(orgId).or(field("org_id").isNull())))
                .fetchOptional(this::map);
    }

    private InsurancePolicy map(Record r) {
        InsurancePolicy p = new InsurancePolicy();
        p.setId(JooqRecordHelper.toLong(r, "id"));
        p.setOrgId(JooqRecordHelper.str(r, "org_id"));
        p.setPolicyNumber(JooqRecordHelper.str(r, "policy_number"));
        p.setInsurerName(JooqRecordHelper.str(r, "insurer_name"));
        p.setCoverageType(JooqRecordHelper.str(r, "coverage_type"));
        p.setAssetTag(JooqRecordHelper.str(r, "asset_tag"));
        p.setAssetName(JooqRecordHelper.str(r, "asset_name"));
        p.setInsuredValueBwp(JooqRecordHelper.toBigDecimal(r, "insured_value_bwp"));
        p.setPremiumBwp(JooqRecordHelper.toBigDecimal(r, "premium_bwp"));
        p.setStatus(JooqRecordHelper.str(r, "status"));
        p.setStartDate(JooqRecordHelper.toInstant(r, "start_date"));
        p.setExpiryDate(JooqRecordHelper.toInstant(r, "expiry_date"));
        p.setCreatedAt(JooqRecordHelper.toInstant(r, "created_at"));
        return p;
    }
}
