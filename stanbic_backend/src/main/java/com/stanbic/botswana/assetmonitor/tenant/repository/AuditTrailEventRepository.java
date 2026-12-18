package com.stanbic.botswana.assetmonitor.tenant.repository;

import com.stanbic.botswana.assetmonitor.platform.config.MultiTenantDslContextFactory;
import com.stanbic.botswana.assetmonitor.tenant.model.AuditTrailEvent;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.stereotype.Repository;

import java.util.List;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Repository
public class AuditTrailEventRepository {

    private static final org.jooq.Table<?> TBL = table("audit_trail_events");
    private final MultiTenantDslContextFactory dslFactory;

    public AuditTrailEventRepository(MultiTenantDslContextFactory dslFactory) {
        this.dslFactory = dslFactory;
    }

    private DSLContext dsl() {
        return dslFactory.getCurrentTenantContext();
    }

    public AuditTrailEvent save(AuditTrailEvent e) {
        if (e.getId() == null) {
            Record rec = dsl().insertInto(TBL)
                    .columns(field("org_id"), field("occurred_at"), field("event_type"),
                            field("asset_tag"), field("asset_name"), field("from_location"),
                            field("to_location"), field("actor"), field("severity"), field("details"))
                    .values(e.getOrgId(), JooqRecordHelper.toTimestamp(e.getOccurredAt()), e.getEventType(),
                            e.getAssetTag(), e.getAssetName(), e.getFromLocation(),
                            e.getToLocation(), e.getActor(), e.getSeverity(), e.getDetails())
                    .returningResult(field("id", Long.class))
                    .fetchOne();
            if (rec != null) {
                e.setId(rec.get(0, Long.class));
            }
        } else {
            dsl().update(TBL)
                    .set(field("org_id"), e.getOrgId())
                    .set(field("occurred_at"), JooqRecordHelper.toTimestamp(e.getOccurredAt()))
                    .set(field("event_type"), e.getEventType())
                    .set(field("asset_tag"), e.getAssetTag())
                    .set(field("asset_name"), e.getAssetName())
                    .set(field("from_location"), e.getFromLocation())
                    .set(field("to_location"), e.getToLocation())
                    .set(field("actor"), e.getActor())
                    .set(field("severity"), e.getSeverity())
                    .set(field("details"), e.getDetails())
                    .where(field("id").eq(e.getId()))
                    .execute();
        }
        return e;
    }

    public List<AuditTrailEvent> saveAll(Iterable<AuditTrailEvent> items) {
        List<AuditTrailEvent> res = new java.util.ArrayList<>();
        for (AuditTrailEvent e : items) {
            res.add(save(e));
        }
        return res;
    }

    public List<AuditTrailEvent> findTop200ByOrderByOccurredAtDesc() {
        return dsl().selectFrom(TBL)
                .orderBy(field("occurred_at").desc())
                .limit(200)
                .fetch(this::map);
    }

    public List<AuditTrailEvent> findByAssetTagOrderByOccurredAtDesc(String assetTag) {
        return dsl().selectFrom(TBL)
                .where(field("asset_tag").eq(assetTag))
                .orderBy(field("occurred_at").desc())
                .fetch(this::map);
    }

    public List<AuditTrailEvent> findTop200ForTenantOrderByOccurredAtDesc(String orgId) {
        return dsl().selectFrom(TBL)
                .where(field("org_id").eq(orgId).or(field("org_id").isNull()))
                .orderBy(field("occurred_at").desc())
                .limit(200)
                .fetch(this::map);
    }

    public List<AuditTrailEvent> findByAssetTagForTenantOrderByOccurredAtDesc(String assetTag, String orgId) {
        return dsl().selectFrom(TBL)
                .where(field("asset_tag").eq(assetTag)
                        .and(field("org_id").eq(orgId).or(field("org_id").isNull())))
                .orderBy(field("occurred_at").desc())
                .fetch(this::map);
    }

    private AuditTrailEvent map(Record r) {
        AuditTrailEvent e = new AuditTrailEvent();
        e.setId(JooqRecordHelper.toLong(r, "id"));
        e.setOrgId(JooqRecordHelper.str(r, "org_id"));
        e.setOccurredAt(JooqRecordHelper.toInstant(r, "occurred_at"));
        e.setEventType(JooqRecordHelper.str(r, "event_type"));
        e.setAssetTag(JooqRecordHelper.str(r, "asset_tag"));
        e.setAssetName(JooqRecordHelper.str(r, "asset_name"));
        e.setFromLocation(JooqRecordHelper.str(r, "from_location"));
        e.setToLocation(JooqRecordHelper.str(r, "to_location"));
        e.setActor(JooqRecordHelper.str(r, "actor"));
        e.setSeverity(JooqRecordHelper.str(r, "severity"));
        e.setDetails(JooqRecordHelper.str(r, "details"));
        return e;
    }
}
