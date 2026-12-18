package com.stanbic.botswana.assetmonitor.tenant.repository;

import com.stanbic.botswana.assetmonitor.platform.config.MultiTenantDslContextFactory;
import com.stanbic.botswana.assetmonitor.tenant.model.OperationalRecord;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.stereotype.Repository;

import java.util.List;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Repository
public class OperationalRecordRepository {

    private static final org.jooq.Table<?> TBL = table("operational_records");
    private final MultiTenantDslContextFactory dslFactory;

    public OperationalRecordRepository(MultiTenantDslContextFactory dslFactory) {
        this.dslFactory = dslFactory;
    }

    private DSLContext dsl() {
        return dslFactory.getCurrentTenantContext();
    }

    public OperationalRecord save(OperationalRecord o) {
        if (o.getId() == null) {
            Record rec = dsl().insertInto(TBL)
                    .columns(field("org_id"), field("record_type"), field("reference_no"),
                            field("asset_tag"), field("asset_name"), field("title"),
                            field("description"), field("party_or_vendor"), field("status"),
                            field("amount_bwp"), field("record_date"), field("due_date"))
                    .values(o.getOrgId(), o.getRecordType(), o.getReferenceNo(),
                            o.getAssetTag(), o.getAssetName(), o.getTitle(),
                            o.getDescription(), o.getPartyOrVendor(), o.getStatus(),
                            o.getAmountBwp(), JooqRecordHelper.toTimestamp(o.getRecordDate()),
                            JooqRecordHelper.toTimestamp(o.getDueDate()))
                    .returningResult(field("id", Long.class))
                    .fetchOne();
            if (rec != null) {
                o.setId(rec.get(0, Long.class));
            }
        } else {
            dsl().update(TBL)
                    .set(field("org_id"), o.getOrgId())
                    .set(field("record_type"), o.getRecordType())
                    .set(field("reference_no"), o.getReferenceNo())
                    .set(field("asset_tag"), o.getAssetTag())
                    .set(field("asset_name"), o.getAssetName())
                    .set(field("title"), o.getTitle())
                    .set(field("description"), o.getDescription())
                    .set(field("party_or_vendor"), o.getPartyOrVendor())
                    .set(field("status"), o.getStatus())
                    .set(field("amount_bwp"), o.getAmountBwp())
                    .set(field("record_date"), JooqRecordHelper.toTimestamp(o.getRecordDate()))
                    .set(field("due_date"), JooqRecordHelper.toTimestamp(o.getDueDate()))
                    .where(field("id").eq(o.getId()))
                    .execute();
        }
        return o;
    }

    public List<OperationalRecord> saveAll(Iterable<OperationalRecord> items) {
        List<OperationalRecord> res = new java.util.ArrayList<>();
        for (OperationalRecord o : items) {
            res.add(save(o));
        }
        return res;
    }

    public java.util.Optional<OperationalRecord> findById(Long id) {
        if (id == null) return java.util.Optional.empty();
        return dsl().selectFrom(TBL).where(field("id").eq(id)).fetchOptional(this::map);
    }

    public long count() {
        Long cnt = dsl().selectCount().from(TBL).fetchOne(0, Long.class);
        return cnt != null ? cnt : 0L;
    }

    public List<OperationalRecord> findByRecordTypeOrderByRecordDateDesc(String recordType) {
        return dsl().selectFrom(TBL)
                .where(field("record_type").eq(recordType))
                .orderBy(field("record_date").desc())
                .fetch(this::map);
    }

    public List<OperationalRecord> findAllByOrderByRecordDateDesc() {
        return dsl().selectFrom(TBL).orderBy(field("record_date").desc()).fetch(this::map);
    }

    public List<OperationalRecord> findByRecordTypeForTenantOrderByRecordDateDesc(String recordType, String orgId) {
        return dsl().selectFrom(TBL)
                .where(field("record_type").eq(recordType)
                        .and(field("org_id").eq(orgId).or(field("org_id").isNull())))
                .orderBy(field("record_date").desc())
                .fetch(this::map);
    }

    public List<OperationalRecord> findAllForTenantOrderByRecordDateDesc(String orgId) {
        return dsl().selectFrom(TBL)
                .where(field("org_id").eq(orgId).or(field("org_id").isNull()))
                .orderBy(field("record_date").desc())
                .fetch(this::map);
    }

    private OperationalRecord map(Record r) {
        OperationalRecord o = new OperationalRecord();
        o.setId(JooqRecordHelper.toLong(r, "id"));
        o.setOrgId(JooqRecordHelper.str(r, "org_id"));
        o.setRecordType(JooqRecordHelper.str(r, "record_type"));
        o.setReferenceNo(JooqRecordHelper.str(r, "reference_no"));
        o.setAssetTag(JooqRecordHelper.str(r, "asset_tag"));
        o.setAssetName(JooqRecordHelper.str(r, "asset_name"));
        o.setTitle(JooqRecordHelper.str(r, "title"));
        o.setDescription(JooqRecordHelper.str(r, "description"));
        o.setPartyOrVendor(JooqRecordHelper.str(r, "party_or_vendor"));
        o.setStatus(JooqRecordHelper.str(r, "status"));
        o.setAmountBwp(JooqRecordHelper.toBigDecimal(r, "amount_bwp"));
        o.setRecordDate(JooqRecordHelper.toInstant(r, "record_date"));
        o.setDueDate(JooqRecordHelper.toInstant(r, "due_date"));
        return o;
    }
}
