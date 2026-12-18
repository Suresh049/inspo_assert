package com.stanbic.botswana.assetmonitor.tenant.repository;

import com.stanbic.botswana.assetmonitor.platform.config.MultiTenantDslContextFactory;
import com.stanbic.botswana.assetmonitor.tenant.model.LocationZone;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Repository
public class LocationZoneRepository {

    private static final org.jooq.Table<?> TBL = table("location_zones");
    private final MultiTenantDslContextFactory dslFactory;

    public LocationZoneRepository(MultiTenantDslContextFactory dslFactory) {
        this.dslFactory = dslFactory;
    }

    private DSLContext dsl() {
        return dslFactory.getCurrentTenantContext();
    }

    public LocationZone save(LocationZone z) {
        if (z.getId() == null) {
            Record rec = dsl().insertInto(TBL)
                    .columns(field("org_id"), field("zone_code"), field("building_name"),
                            field("floor_name"), field("area_name"), field("exit_gate"),
                            field("restricted"), field("external_premises"))
                    .values(z.getOrgId(), z.getZoneCode(), z.getBuildingName(),
                            z.getFloorName(), z.getAreaName(), z.isExitGate(),
                            z.isRestricted(), z.isExternalPremises())
                    .returningResult(field("id", Long.class))
                    .fetchOne();
            if (rec != null) {
                z.setId(rec.get(0, Long.class));
            }
        } else {
            dsl().update(TBL)
                    .set(field("org_id"), z.getOrgId())
                    .set(field("zone_code"), z.getZoneCode())
                    .set(field("building_name"), z.getBuildingName())
                    .set(field("floor_name"), z.getFloorName())
                    .set(field("area_name"), z.getAreaName())
                    .set(field("exit_gate"), z.isExitGate())
                    .set(field("restricted"), z.isRestricted())
                    .set(field("external_premises"), z.isExternalPremises())
                    .where(field("id").eq(z.getId()))
                    .execute();
        }
        return z;
    }

    public List<LocationZone> saveAll(Iterable<LocationZone> items) {
        List<LocationZone> res = new ArrayList<>();
        for (LocationZone z : items) {
            res.add(save(z));
        }
        return res;
    }

    public Optional<LocationZone> findById(Long id) {
        if (id == null) return Optional.empty();
        return dsl().selectFrom(TBL).where(field("id").eq(id)).fetchOptional(this::map);
    }

    public Optional<LocationZone> findByZoneCode(String zoneCode) {
        return dsl().selectFrom(TBL).where(field("zone_code").eq(zoneCode)).fetchOptional(this::map);
    }

    public List<LocationZone> findAllForTenant(String orgId) {
        return dsl().selectFrom(TBL)
                .where(field("org_id").eq(orgId).or(field("org_id").isNull()))
                .orderBy(field("id").asc())
                .fetch(this::map);
    }

    public Optional<LocationZone> findByZoneCodeForTenant(String zoneCode, String orgId) {
        return dsl().selectFrom(TBL)
                .where(field("zone_code").eq(zoneCode)
                        .and(field("org_id").eq(orgId).or(field("org_id").isNull())))
                .fetchOptional(this::map);
    }

    public long countForTenant(String orgId) {
        Long cnt = dsl().selectCount().from(TBL)
                .where(field("org_id").eq(orgId).or(field("org_id").isNull()))
                .fetchOne(0, Long.class);
        return cnt != null ? cnt : 0L;
    }

    private LocationZone map(Record r) {
        LocationZone z = new LocationZone();
        z.setId(JooqRecordHelper.toLong(r, "id"));
        z.setOrgId(JooqRecordHelper.str(r, "org_id"));
        z.setZoneCode(JooqRecordHelper.str(r, "zone_code"));
        z.setBuildingName(JooqRecordHelper.str(r, "building_name"));
        z.setFloorName(JooqRecordHelper.str(r, "floor_name"));
        z.setAreaName(JooqRecordHelper.str(r, "area_name"));
        z.setExitGate(JooqRecordHelper.toBool(r, "exit_gate"));
        z.setRestricted(JooqRecordHelper.toBool(r, "restricted"));
        z.setExternalPremises(JooqRecordHelper.toBool(r, "external_premises"));
        return z;
    }
}
