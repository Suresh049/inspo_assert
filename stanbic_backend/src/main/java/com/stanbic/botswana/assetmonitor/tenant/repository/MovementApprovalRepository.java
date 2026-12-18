package com.stanbic.botswana.assetmonitor.tenant.repository;

import com.stanbic.botswana.assetmonitor.platform.config.MultiTenantDslContextFactory;
import com.stanbic.botswana.assetmonitor.tenant.model.MovementApproval;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Repository
public class MovementApprovalRepository {

    private static final org.jooq.Table<?> TBL = table("movement_approvals");
    private final MultiTenantDslContextFactory dslFactory;
    private final FixedAssetRepository assetRepo;
    private final LocationZoneRepository zoneRepo;

    public MovementApprovalRepository(
            MultiTenantDslContextFactory dslFactory,
            FixedAssetRepository assetRepo,
            LocationZoneRepository zoneRepo) {
        this.dslFactory = dslFactory;
        this.assetRepo = assetRepo;
        this.zoneRepo = zoneRepo;
    }

    private DSLContext dsl() {
        return dslFactory.getCurrentTenantContext();
    }

    public MovementApproval save(MovementApproval m) {
        Long assetId = m.getAsset() != null ? m.getAsset().getId() : null;
        Long fromZoneId = m.getFromZone() != null ? m.getFromZone().getId() : null;
        Long toZoneId = m.getToZone() != null ? m.getToZone().getId() : null;
        if (m.getId() == null) {
            Record rec = dsl().insertInto(TBL)
                    .columns(field("org_id"), field("pass_number"), field("asset_id"),
                            field("from_zone_id"), field("to_zone_id"), field("approved_by"),
                            field("reason"), field("valid_from"), field("valid_until"), field("active"))
                    .values(m.getOrgId(), m.getPassNumber(), assetId,
                            fromZoneId, toZoneId, m.getApprovedBy(),
                            m.getReason(), JooqRecordHelper.toTimestamp(m.getValidFrom()),
                            JooqRecordHelper.toTimestamp(m.getValidUntil()), m.isActive())
                    .returningResult(field("id", Long.class))
                    .fetchOne();
            if (rec != null) {
                m.setId(rec.get(0, Long.class));
            }
        } else {
            dsl().update(TBL)
                    .set(field("org_id"), m.getOrgId())
                    .set(field("pass_number"), m.getPassNumber())
                    .set(field("asset_id"), assetId)
                    .set(field("from_zone_id"), fromZoneId)
                    .set(field("to_zone_id"), toZoneId)
                    .set(field("approved_by"), m.getApprovedBy())
                    .set(field("reason"), m.getReason())
                    .set(field("valid_from"), JooqRecordHelper.toTimestamp(m.getValidFrom()))
                    .set(field("valid_until"), JooqRecordHelper.toTimestamp(m.getValidUntil()))
                    .set(field("active"), m.isActive())
                    .where(field("id").eq(m.getId()))
                    .execute();
        }
        return m;
    }

    public Optional<MovementApproval> findById(Long id) {
        if (id == null) return Optional.empty();
        return dsl().selectFrom(TBL).where(field("id").eq(id)).fetchOptional(this::map);
    }

    public List<MovementApproval> findByAssetIdAndActiveTrue(Long assetId) {
        return dsl().selectFrom(TBL)
                .where(field("asset_id").eq(assetId).and(field("active").isTrue()))
                .fetch(this::map);
    }

    public List<MovementApproval> findAllForTenant(String orgId) {
        return dsl().selectFrom(TBL)
                .where(field("org_id").eq(orgId).or(field("org_id").isNull()))
                .orderBy(field("id").desc())
                .fetch(this::map);
    }

    private MovementApproval map(Record r) {
        MovementApproval m = new MovementApproval();
        m.setId(JooqRecordHelper.toLong(r, "id"));
        m.setOrgId(JooqRecordHelper.str(r, "org_id"));
        m.setPassNumber(JooqRecordHelper.str(r, "pass_number"));
        Long assetId = JooqRecordHelper.toLong(r, "asset_id");
        if (assetId != null) assetRepo.findById(assetId).ifPresent(m::setAsset);
        Long fromZoneId = JooqRecordHelper.toLong(r, "from_zone_id");
        if (fromZoneId != null) zoneRepo.findById(fromZoneId).ifPresent(m::setFromZone);
        Long toZoneId = JooqRecordHelper.toLong(r, "to_zone_id");
        if (toZoneId != null) zoneRepo.findById(toZoneId).ifPresent(m::setToZone);
        m.setApprovedBy(JooqRecordHelper.str(r, "approved_by"));
        m.setReason(JooqRecordHelper.str(r, "reason"));
        m.setValidFrom(JooqRecordHelper.toInstant(r, "valid_from"));
        m.setValidUntil(JooqRecordHelper.toInstant(r, "valid_until"));
        m.setActive(JooqRecordHelper.toBool(r, "active"));
        return m;
    }
}
