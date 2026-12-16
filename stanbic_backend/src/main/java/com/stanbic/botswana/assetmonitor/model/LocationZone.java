package com.stanbic.botswana.assetmonitor.model;

import com.stanbic.botswana.assetmonitor.tenant.TenantContext;
import jakarta.persistence.*;

@Entity
@Table(name = "location_zones", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"org_id", "zone_code"})
})
public class LocationZone {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "org_id", length = 64)
    private String orgId = "ORG-STANBIC-BW";

    @Column(name = "zone_code", nullable = false)
    private String zoneCode;

    @Column(nullable = false)
    private String buildingName;

    @Column(nullable = false)
    private String floorName;

    @Column(nullable = false)
    private String areaName;

    private boolean exitGate;
    private boolean restricted;
    private boolean externalPremises;

    @PrePersist
    public void prePersistTenant() {
        if (orgId == null || orgId.isBlank()) {
            orgId = TenantContext.getCurrentTenant();
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getOrgId() { return orgId; }
    public void setOrgId(String orgId) { this.orgId = orgId; }

    public String getZoneCode() { return zoneCode; }
    public void setZoneCode(String zoneCode) { this.zoneCode = zoneCode; }

    public String getBuildingName() { return buildingName; }
    public void setBuildingName(String buildingName) { this.buildingName = buildingName; }

    public String getFloorName() { return floorName; }
    public void setFloorName(String floorName) { this.floorName = floorName; }

    public String getAreaName() { return areaName; }
    public void setAreaName(String areaName) { this.areaName = areaName; }

    public boolean isExitGate() { return exitGate; }
    public void setExitGate(boolean exitGate) { this.exitGate = exitGate; }

    public boolean isRestricted() { return restricted; }
    public void setRestricted(boolean restricted) { this.restricted = restricted; }

    public boolean isExternalPremises() { return externalPremises; }
    public void setExternalPremises(boolean externalPremises) { this.externalPremises = externalPremises; }

    public String getFullLocation() {
        return buildingName + " / " + floorName + " / " + areaName;
    }
}
