package com.stanbic.botswana.assetmonitor.tenant.repository;

import com.stanbic.botswana.assetmonitor.platform.config.MultiTenantDslContextFactory;
import com.stanbic.botswana.assetmonitor.tenant.model.FixedAsset;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Repository
public class FixedAssetRepository {

    private static final org.jooq.Table<?> TBL = table("fixed_assets");
    private final MultiTenantDslContextFactory dslFactory;
    private final LocationZoneRepository zoneRepo;

    public FixedAssetRepository(MultiTenantDslContextFactory dslFactory, LocationZoneRepository zoneRepo) {
        this.dslFactory = dslFactory;
        this.zoneRepo = zoneRepo;
    }

    private DSLContext dsl() {
        return dslFactory.getCurrentTenantContext();
    }

    public FixedAsset save(FixedAsset a) {
        Long recZoneId = a.getRecordedZone() != null ? a.getRecordedZone().getId() : null;
        Long obsZoneId = a.getObservedZone() != null ? a.getObservedZone().getId() : null;
        if (a.getId() == null) {
            Record rec = dsl().insertInto(TBL)
                    .columns(field("org_id"), field("asset_tag"), field("asset_name"), field("category"),
                            field("serial_number"), field("tag_type"), field("rfid_epc"), field("ble_beacon_mac"),
                            field("custodian"), field("department"), field("book_value_bwp"),
                            field("recorded_zone_id"), field("observed_zone_id"), field("last_reader_code"),
                            field("last_rssi"), field("last_seen_at"), field("signal_status"), field("tracking_status"))
                    .values(a.getOrgId(), a.getAssetTag(), a.getAssetName(), a.getCategory(),
                            a.getSerialNumber(), a.getTagType(), a.getRfidEpc(), a.getBleBeaconMac(),
                            a.getCustodian(), a.getDepartment(), a.getBookValueBwp(),
                            recZoneId, obsZoneId, a.getLastReaderCode(),
                            a.getLastRssi(), JooqRecordHelper.toTimestamp(a.getLastSeenAt()),
                            a.getSignalStatus(), a.getTrackingStatus())
                    .returningResult(field("id", Long.class))
                    .fetchOne();
            if (rec != null) {
                a.setId(rec.get(0, Long.class));
            }
        } else {
            dsl().update(TBL)
                    .set(field("org_id"), a.getOrgId())
                    .set(field("asset_tag"), a.getAssetTag())
                    .set(field("asset_name"), a.getAssetName())
                    .set(field("category"), a.getCategory())
                    .set(field("serial_number"), a.getSerialNumber())
                    .set(field("tag_type"), a.getTagType())
                    .set(field("rfid_epc"), a.getRfidEpc())
                    .set(field("ble_beacon_mac"), a.getBleBeaconMac())
                    .set(field("custodian"), a.getCustodian())
                    .set(field("department"), a.getDepartment())
                    .set(field("book_value_bwp"), a.getBookValueBwp())
                    .set(field("recorded_zone_id"), recZoneId)
                    .set(field("observed_zone_id"), obsZoneId)
                    .set(field("last_reader_code"), a.getLastReaderCode())
                    .set(field("last_rssi"), a.getLastRssi())
                    .set(field("last_seen_at"), JooqRecordHelper.toTimestamp(a.getLastSeenAt()))
                    .set(field("signal_status"), a.getSignalStatus())
                    .set(field("tracking_status"), a.getTrackingStatus())
                    .where(field("id").eq(a.getId()))
                    .execute();
        }
        return a;
    }

    public List<FixedAsset> saveAll(Iterable<FixedAsset> items) {
        List<FixedAsset> res = new java.util.ArrayList<>();
        for (FixedAsset a : items) {
            res.add(save(a));
        }
        return res;
    }

    public Optional<FixedAsset> findById(Long id) {
        if (id == null) return Optional.empty();
        return dsl().selectFrom(TBL).where(field("id").eq(id)).fetchOptional(this::map);
    }

    public Optional<FixedAsset> findByAssetTag(String assetTag) {
        return dsl().selectFrom(TBL).where(field("asset_tag").eq(assetTag)).fetchOptional(this::map);
    }

    public Optional<FixedAsset> findByRfidEpc(String rfidEpc) {
        return dsl().selectFrom(TBL).where(field("rfid_epc").eq(rfidEpc)).fetchOptional(this::map);
    }

    public Optional<FixedAsset> findByBleBeaconMac(String bleBeaconMac) {
        return dsl().selectFrom(TBL).where(field("ble_beacon_mac").eq(bleBeaconMac)).fetchOptional(this::map);
    }

    public List<FixedAsset> findAllForTenant(String orgId) {
        return dsl().selectFrom(TBL)
                .where(field("org_id").eq(orgId).or(field("org_id").isNull()))
                .orderBy(field("id").asc())
                .fetch(this::map);
    }

    public Optional<FixedAsset> findByAssetTagForTenant(String assetTag, String orgId) {
        return dsl().selectFrom(TBL)
                .where(field("asset_tag").eq(assetTag)
                        .and(field("org_id").eq(orgId).or(field("org_id").isNull())))
                .fetchOptional(this::map);
    }

    public Optional<FixedAsset> findByRfidEpcForTenant(String rfidEpc, String orgId) {
        return dsl().selectFrom(TBL)
                .where(field("rfid_epc").eq(rfidEpc)
                        .and(field("org_id").eq(orgId).or(field("org_id").isNull())))
                .fetchOptional(this::map);
    }

    public Optional<FixedAsset> findByBleBeaconMacForTenant(String bleBeaconMac, String orgId) {
        return dsl().selectFrom(TBL)
                .where(field("ble_beacon_mac").eq(bleBeaconMac)
                        .and(field("org_id").eq(orgId).or(field("org_id").isNull())))
                .fetchOptional(this::map);
    }

    private FixedAsset map(Record r) {
        FixedAsset a = new FixedAsset();
        a.setId(JooqRecordHelper.toLong(r, "id"));
        a.setOrgId(JooqRecordHelper.str(r, "org_id"));
        a.setAssetTag(JooqRecordHelper.str(r, "asset_tag"));
        a.setAssetName(JooqRecordHelper.str(r, "asset_name"));
        a.setCategory(JooqRecordHelper.str(r, "category"));
        a.setSerialNumber(JooqRecordHelper.str(r, "serial_number"));
        a.setTagType(JooqRecordHelper.str(r, "tag_type"));
        a.setRfidEpc(JooqRecordHelper.str(r, "rfid_epc"));
        a.setBleBeaconMac(JooqRecordHelper.str(r, "ble_beacon_mac"));
        a.setCustodian(JooqRecordHelper.str(r, "custodian"));
        a.setDepartment(JooqRecordHelper.str(r, "department"));
        a.setBookValueBwp(JooqRecordHelper.toBigDecimal(r, "book_value_bwp"));

        Long recZoneId = JooqRecordHelper.toLong(r, "recorded_zone_id");
        if (recZoneId != null) {
            zoneRepo.findById(recZoneId).ifPresent(a::setRecordedZone);
        }
        Long obsZoneId = JooqRecordHelper.toLong(r, "observed_zone_id");
        if (obsZoneId != null) {
            zoneRepo.findById(obsZoneId).ifPresent(a::setObservedZone);
        }

        a.setLastReaderCode(JooqRecordHelper.str(r, "last_reader_code"));
        a.setLastRssi(JooqRecordHelper.toInt(r, "last_rssi"));
        a.setLastSeenAt(JooqRecordHelper.toInstant(r, "last_seen_at"));
        a.setSignalStatus(JooqRecordHelper.str(r, "signal_status"));
        a.setTrackingStatus(JooqRecordHelper.str(r, "tracking_status"));
        return a;
    }
}
