package com.stanbic.botswana.assetmonitor.tenant.repository;

import com.stanbic.botswana.assetmonitor.platform.config.MultiTenantDslContextFactory;
import com.stanbic.botswana.assetmonitor.tenant.model.AssetAlert;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Repository
public class AssetAlertRepository {

    private static final org.jooq.Table<?> TBL = table("asset_alerts");
    private final MultiTenantDslContextFactory dslFactory;
    private final FixedAssetRepository assetRepo;

    public AssetAlertRepository(MultiTenantDslContextFactory dslFactory, FixedAssetRepository assetRepo) {
        this.dslFactory = dslFactory;
        this.assetRepo = assetRepo;
    }

    private DSLContext dsl() {
        return dslFactory.getCurrentTenantContext();
    }

    public AssetAlert save(AssetAlert a) {
        Long assetId = a.getAsset() != null ? a.getAsset().getId() : null;
        if (a.getId() == null) {
            Record rec = dsl().insertInto(TBL)
                    .columns(field("org_id"), field("alert_type"), field("severity"), field("asset_id"),
                            field("from_location"), field("to_location"), field("message"), field("status"),
                            field("triggered_at"), field("resolved_at"), field("resolved_by"), field("resolution_notes"))
                    .values(a.getOrgId(), a.getAlertType(), a.getSeverity(), assetId,
                            a.getFromLocation(), a.getToLocation(), a.getMessage(), a.getStatus(),
                            JooqRecordHelper.toTimestamp(a.getTriggeredAt()),
                            JooqRecordHelper.toTimestamp(a.getResolvedAt()),
                            a.getResolvedBy(), a.getResolutionNotes())
                    .returningResult(field("id", Long.class))
                    .fetchOne();
            if (rec != null) {
                a.setId(rec.get(0, Long.class));
            }
        } else {
            dsl().update(TBL)
                    .set(field("org_id"), a.getOrgId())
                    .set(field("alert_type"), a.getAlertType())
                    .set(field("severity"), a.getSeverity())
                    .set(field("asset_id"), assetId)
                    .set(field("from_location"), a.getFromLocation())
                    .set(field("to_location"), a.getToLocation())
                    .set(field("message"), a.getMessage())
                    .set(field("status"), a.getStatus())
                    .set(field("triggered_at"), JooqRecordHelper.toTimestamp(a.getTriggeredAt()))
                    .set(field("resolved_at"), JooqRecordHelper.toTimestamp(a.getResolvedAt()))
                    .set(field("resolved_by"), a.getResolvedBy())
                    .set(field("resolution_notes"), a.getResolutionNotes())
                    .where(field("id").eq(a.getId()))
                    .execute();
        }
        return a;
    }

    public Optional<AssetAlert> findById(Long id) {
        if (id == null) return Optional.empty();
        return dsl().selectFrom(TBL).where(field("id").eq(id)).fetchOptional(this::map);
    }

    public List<AssetAlert> findAllByOrderByTriggeredAtDesc() {
        return dsl().selectFrom(TBL).orderBy(field("triggered_at").desc()).fetch(this::map);
    }

    public List<AssetAlert> findByStatusOrderByTriggeredAtDesc(String status) {
        return dsl().selectFrom(TBL)
                .where(field("status").eq(status))
                .orderBy(field("triggered_at").desc())
                .fetch(this::map);
    }

    public boolean existsByAssetIdAndAlertTypeAndStatusNot(Long assetId, String alertType, String status) {
        Integer cnt = dsl().selectCount().from(TBL)
                .where(field("asset_id").eq(assetId)
                        .and(field("alert_type").eq(alertType))
                        .and(field("status").ne(status)))
                .fetchOne(0, Integer.class);
        return cnt != null && cnt > 0;
    }

    public List<AssetAlert> findAllForTenantOrderByTriggeredAtDesc(String orgId) {
        return dsl().selectFrom(TBL)
                .where(field("org_id").eq(orgId).or(field("org_id").isNull()))
                .orderBy(field("triggered_at").desc())
                .fetch(this::map);
    }

    public List<AssetAlert> findByStatusForTenantOrderByTriggeredAtDesc(String status, String orgId) {
        return dsl().selectFrom(TBL)
                .where(field("status").eq(status)
                        .and(field("org_id").eq(orgId).or(field("org_id").isNull())))
                .orderBy(field("triggered_at").desc())
                .fetch(this::map);
    }

    private AssetAlert map(Record r) {
        AssetAlert a = new AssetAlert();
        a.setId(JooqRecordHelper.toLong(r, "id"));
        a.setOrgId(JooqRecordHelper.str(r, "org_id"));
        a.setAlertType(JooqRecordHelper.str(r, "alert_type"));
        a.setSeverity(JooqRecordHelper.str(r, "severity"));
        Long assetId = JooqRecordHelper.toLong(r, "asset_id");
        if (assetId != null) {
            assetRepo.findById(assetId).ifPresent(a::setAsset);
        }
        a.setFromLocation(JooqRecordHelper.str(r, "from_location"));
        a.setToLocation(JooqRecordHelper.str(r, "to_location"));
        a.setMessage(JooqRecordHelper.str(r, "message"));
        a.setStatus(JooqRecordHelper.str(r, "status"));
        a.setTriggeredAt(JooqRecordHelper.toInstant(r, "triggered_at"));
        a.setResolvedAt(JooqRecordHelper.toInstant(r, "resolved_at"));
        a.setResolvedBy(JooqRecordHelper.str(r, "resolved_by"));
        a.setResolutionNotes(JooqRecordHelper.str(r, "resolution_notes"));
        return a;
    }
}
