package com.stanbic.botswana.assetmonitor.tenant.repository;

import com.stanbic.botswana.assetmonitor.platform.config.MultiTenantDslContextFactory;
import com.stanbic.botswana.assetmonitor.tenant.model.Bidder;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Repository
public class BidderRepository {

    private static final org.jooq.Table<?> TBL = table("bidders");
    private final MultiTenantDslContextFactory dslFactory;

    public BidderRepository(MultiTenantDslContextFactory dslFactory) {
        this.dslFactory = dslFactory;
    }

    private DSLContext dsl() {
        return dslFactory.getCurrentTenantContext();
    }

    public Bidder save(Bidder b) {
        if (b.getId() == null) {
            Record rec = dsl().insertInto(TBL)
                    .columns(field("org_id"), field("bidder_code"), field("full_name"),
                            field("company_name"), field("email"), field("phone_no"),
                            field("national_id_or_reg_no"), field("asset_tag"),
                            field("bid_amount_bwp"), field("status"), field("created_at"))
                    .values(b.getOrgId(), b.getBidderCode(), b.getFullName(),
                            b.getCompanyName(), b.getEmail(), b.getPhoneNo(),
                            b.getNationalIdOrRegNo(), b.getAssetTag(),
                            b.getBidAmountBwp(), b.getStatus(),
                            JooqRecordHelper.toTimestamp(b.getCreatedAt()))
                    .returningResult(field("id", Long.class))
                    .fetchOne();
            if (rec != null) {
                b.setId(rec.get(0, Long.class));
            }
        } else {
            dsl().update(TBL)
                    .set(field("org_id"), b.getOrgId())
                    .set(field("bidder_code"), b.getBidderCode())
                    .set(field("full_name"), b.getFullName())
                    .set(field("company_name"), b.getCompanyName())
                    .set(field("email"), b.getEmail())
                    .set(field("phone_no"), b.getPhoneNo())
                    .set(field("national_id_or_reg_no"), b.getNationalIdOrRegNo())
                    .set(field("asset_tag"), b.getAssetTag())
                    .set(field("bid_amount_bwp"), b.getBidAmountBwp())
                    .set(field("status"), b.getStatus())
                    .where(field("id").eq(b.getId()))
                    .execute();
        }
        return b;
    }

    public List<Bidder> findByOrgIdOrderByCreatedAtDesc(String orgId) {
        return dsl().selectFrom(TBL)
                .where(field("org_id").eq(orgId).or(field("org_id").isNull()))
                .orderBy(field("created_at").desc())
                .fetch(this::map);
    }

    public Optional<Bidder> findByIdAndOrgId(Long id, String orgId) {
        if (id == null) return Optional.empty();
        return dsl().selectFrom(TBL)
                .where(field("id").eq(id).and(field("org_id").eq(orgId).or(field("org_id").isNull())))
                .fetchOptional(this::map);
    }

    private Bidder map(Record r) {
        Bidder b = new Bidder();
        b.setId(JooqRecordHelper.toLong(r, "id"));
        b.setOrgId(JooqRecordHelper.str(r, "org_id"));
        b.setBidderCode(JooqRecordHelper.str(r, "bidder_code"));
        b.setFullName(JooqRecordHelper.str(r, "full_name"));
        b.setCompanyName(JooqRecordHelper.str(r, "company_name"));
        b.setEmail(JooqRecordHelper.str(r, "email"));
        b.setPhoneNo(JooqRecordHelper.str(r, "phone_no"));
        b.setNationalIdOrRegNo(JooqRecordHelper.str(r, "national_id_or_reg_no"));
        b.setAssetTag(JooqRecordHelper.str(r, "asset_tag"));
        b.setBidAmountBwp(JooqRecordHelper.toBigDecimal(r, "bid_amount_bwp"));
        b.setStatus(JooqRecordHelper.str(r, "status"));
        b.setCreatedAt(JooqRecordHelper.toInstant(r, "created_at"));
        return b;
    }
}
