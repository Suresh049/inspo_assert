package com.stanbic.botswana.assetmonitor.model;

import jakarta.persistence.*;

@Entity
@Table(name = "location_zones")
public class LocationZone {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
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

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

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
