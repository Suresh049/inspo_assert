package com.stanbic.botswana.assetmonitor.tenant.repository;

import com.stanbic.botswana.assetmonitor.platform.config.MultiTenantDslContextFactory;
import com.stanbic.botswana.assetmonitor.tenant.model.ReconciliationException;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Repository
public class ReconciliationExceptionRepository {

    private static final org.jooq.Table<?> TBL = table("reconciliation_exceptions");
    private final MultiTenantDslContextFactory dslFactory;
    private final FixedAssetRepository assetRepo;

    public ReconciliationExceptionRepository(
            MultiTenantDslContextFactory dslFactory,
            FixedAssetRepository assetRepo) {
        this.dslFactory = dslFactory;
        this.assetRepo = assetRepo;
    }

    private DSLContext dsl() {
        return dslFactory.getCurrentTenantContext();
    }

    public ReconciliationException save(ReconciliationException ex) {
        Long assetId = ex.getAsset() != null ? ex.getAsset().getId() : null;
        if (ex.getId() == null) {
            Record rec = dsl().insertInto(TBL)
                    .columns(field("org_id"), field("asset_id"), field("exception_type"),
                            field("recorded_location"), field("observed_location"),
                            field("recorded_custodian"), field("recorded_department"),
                            field("status"), field("detected_at"), field("resolved_at"),
                            field("investigator"), field("resolution_action"), field("resolution_notes"))
                    .values(ex.getOrgId(), assetId, ex.getExceptionType(),
                            ex.getRecordedLocation(), ex.getObservedLocation(),
                            ex.getRecordedCustodian(), ex.getRecordedDepartment(),
                            ex.getStatus(), JooqRecordHelper.toTimestamp(ex.getDetectedAt()),
                            JooqRecordHelper.toTimestamp(ex.getResolvedAt()),
                            ex.getInvestigator(), ex.getResolutionAction(), ex.getResolutionNotes())
                    .returningResult(field("id", Long.class))
                    .fetchOne();
            if (rec != null) {
                ex.setId(rec.get(0, Long.class));
            }
        } else {
            dsl().update(TBL)
                    .set(field("org_id"), ex.getOrgId())
                    .set(field("asset_id"), assetId)
                    .set(field("exception_type"), ex.getExceptionType())
                    .set(field("recorded_location"), ex.getRecordedLocation())
                    .set(field("observed_location"), ex.getObservedLocation())
                    .set(field("recorded_custodian"), ex.getRecordedCustodian())
                    .set(field("recorded_department"), ex.getRecordedDepartment())
                    .set(field("status"), ex.getStatus())
                    .set(field("detected_at"), JooqRecordHelper.toTimestamp(ex.getDetectedAt()))
                    .set(field("resolved_at"), JooqRecordHelper.toTimestamp(ex.getResolvedAt()))
                    .set(field("investigator"), ex.getInvestigator())
                    .set(field("resolution_action"), ex.getResolutionAction())
                    .set(field("resolution_notes"), ex.getResolutionNotes())
                    .where(field("id").eq(ex.getId()))
                    .execute();
        }
        return ex;
    }

    public Optional<ReconciliationException> findById(Long id) {
        if (id == null) return Optional.empty();
        return dsl().selectFrom(TBL).where(field("id").eq(id)).fetchOptional(this::map);
    }

    public List<ReconciliationException> findAllByOrderByDetectedAtDesc() {
        return dsl().selectFrom(TBL).orderBy(field("detected_at").desc()).fetch(this::map);
    }

    public boolean existsByAssetIdAndStatusNot(Long assetId, String status) {
        Integer cnt = dsl().selectCount().from(TBL)
                .where(field("asset_id").eq(assetId).and(field("status").ne(status)))
                .fetchOne(0, Integer.class);
        return cnt != null && cnt > 0;
    }

    public List<ReconciliationException> findAllForTenantOrderByDetectedAtDesc(String orgId) {
        return dsl().selectFrom(TBL)
                .where(field("org_id").eq(orgId).or(field("org_id").isNull()))
                .orderBy(field("detected_at").desc())
                .fetch(this::map);
    }

    private ReconciliationException map(Record r) {
        ReconciliationException ex = new ReconciliationException();
        ex.setId(JooqRecordHelper.toLong(r, "id"));
        ex.setOrgId(JooqRecordHelper.str(r, "org_id"));
        Long assetId = JooqRecordHelper.toLong(r, "asset_id");
        if (assetId != null) assetRepo.findById(assetId).ifPresent(ex::setAsset);
        ex.setExceptionType(JooqRecordHelper.str(r, "exception_type"));
        ex.setRecordedLocation(JooqRecordHelper.str(r, "recorded_location"));
        ex.setObservedLocation(JooqRecordHelper.str(r, "observed_location"));
        ex.setRecordedCustodian(JooqRecordHelper.str(r, "recorded_custodian"));
        ex.setRecordedDepartment(JooqRecordHelper.str(r, "recorded_department"));
        ex.setStatus(JooqRecordHelper.str(r, "status"));
        ex.setDetectedAt(JooqRecordHelper.toInstant(r, "detected_at"));
        ex.setResolvedAt(JooqRecordHelper.toInstant(r, "resolved_at"));
        ex.setInvestigator(JooqRecordHelper.str(r, "investigator"));
        ex.setResolutionAction(JooqRecordHelper.str(r, "resolution_action"));
        ex.setResolutionNotes(JooqRecordHelper.str(r, "resolution_notes"));
        return ex;
    }
}
