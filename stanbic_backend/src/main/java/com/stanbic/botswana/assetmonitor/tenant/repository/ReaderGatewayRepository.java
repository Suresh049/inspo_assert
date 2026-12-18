package com.stanbic.botswana.assetmonitor.tenant.repository;

import com.stanbic.botswana.assetmonitor.platform.config.MultiTenantDslContextFactory;
import com.stanbic.botswana.assetmonitor.tenant.model.ReaderGateway;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Repository
public class ReaderGatewayRepository {

    private static final org.jooq.Table<?> TBL = table("reader_gateways");
    private final MultiTenantDslContextFactory dslFactory;
    private final LocationZoneRepository zoneRepo;

    public ReaderGatewayRepository(MultiTenantDslContextFactory dslFactory, LocationZoneRepository zoneRepo) {
        this.dslFactory = dslFactory;
        this.zoneRepo = zoneRepo;
    }

    private DSLContext dsl() {
        return dslFactory.getCurrentTenantContext();
    }

    public ReaderGateway save(ReaderGateway r) {
        Long zoneId = r.getZone() != null ? r.getZone().getId() : null;
        if (r.getId() == null) {
            Record rec = dsl().insertInto(TBL)
                    .columns(field("org_id"), field("reader_code"), field("name"), field("technology"),
                            field("zone_id"), field("ip_address"), field("status"),
                            field("rssi_threshold"), field("last_heartbeat_at"))
                    .values(r.getOrgId(), r.getReaderCode(), r.getName(), r.getTechnology(),
                            zoneId, r.getIpAddress(), r.getStatus(), r.getRssiThreshold(),
                            JooqRecordHelper.toTimestamp(r.getLastHeartbeatAt()))
                    .returningResult(field("id", Long.class))
                    .fetchOne();
            if (rec != null) {
                r.setId(rec.get(0, Long.class));
            }
        } else {
            dsl().update(TBL)
                    .set(field("org_id"), r.getOrgId())
                    .set(field("reader_code"), r.getReaderCode())
                    .set(field("name"), r.getName())
                    .set(field("technology"), r.getTechnology())
                    .set(field("zone_id"), zoneId)
                    .set(field("ip_address"), r.getIpAddress())
                    .set(field("status"), r.getStatus())
                    .set(field("rssi_threshold"), r.getRssiThreshold())
                    .set(field("last_heartbeat_at"), JooqRecordHelper.toTimestamp(r.getLastHeartbeatAt()))
                    .where(field("id").eq(r.getId()))
                    .execute();
        }
        return r;
    }

    public List<ReaderGateway> saveAll(Iterable<ReaderGateway> items) {
        List<ReaderGateway> res = new java.util.ArrayList<>();
        for (ReaderGateway r : items) {
            res.add(save(r));
        }
        return res;
    }

    public Optional<ReaderGateway> findById(Long id) {
        if (id == null) return Optional.empty();
        return dsl().selectFrom(TBL).where(field("id").eq(id)).fetchOptional(this::map);
    }

    public Optional<ReaderGateway> findByReaderCode(String readerCode) {
        return dsl().selectFrom(TBL).where(field("reader_code").eq(readerCode)).fetchOptional(this::map);
    }

    public List<ReaderGateway> findAllForTenant(String orgId) {
        return dsl().selectFrom(TBL)
                .where(field("org_id").eq(orgId).or(field("org_id").isNull()))
                .orderBy(field("id").asc())
                .fetch(this::map);
    }

    public Optional<ReaderGateway> findByReaderCodeForTenant(String readerCode, String orgId) {
        return dsl().selectFrom(TBL)
                .where(field("reader_code").eq(readerCode)
                        .and(field("org_id").eq(orgId).or(field("org_id").isNull())))
                .fetchOptional(this::map);
    }

    private ReaderGateway map(Record r) {
        ReaderGateway g = new ReaderGateway();
        g.setId(JooqRecordHelper.toLong(r, "id"));
        g.setOrgId(JooqRecordHelper.str(r, "org_id"));
        g.setReaderCode(JooqRecordHelper.str(r, "reader_code"));
        g.setName(JooqRecordHelper.str(r, "name"));
        g.setTechnology(JooqRecordHelper.str(r, "technology"));
        Long zoneId = JooqRecordHelper.toLong(r, "zone_id");
        if (zoneId != null) {
            zoneRepo.findById(zoneId).ifPresent(g::setZone);
        }
        g.setIpAddress(JooqRecordHelper.str(r, "ip_address"));
        g.setStatus(JooqRecordHelper.str(r, "status"));
        g.setRssiThreshold(JooqRecordHelper.toInt(r, "rssi_threshold"));
        g.setLastHeartbeatAt(JooqRecordHelper.toInstant(r, "last_heartbeat_at"));
        return g;
    }
}
