package com.stanbic.botswana.assetmonitor.tenant.model;

import com.stanbic.botswana.assetmonitor.platform.multitenancy.TenantContext;
import java.math.BigDecimal;
import java.time.Instant;

public class FixedAsset {

    private Long id;

    private String orgId = "ORG-STANBIC-BW";

    private String assetTag; // Existing bank fixed asset tag (e.g., SBB-FA-00101)

    private String assetName;

    private String category; // IT Equipment, Security, Banking Terminal, Furniture, Cash Handling
    private String serialNumber;

    // Live Tagging Integration (EOI 2.1)
    private String tagType; // UHF_RFID, BLE_BEACON, HYBRID, BARCODE_ONLY
    private String rfidEpc;
    private String bleBeaconMac;

    // Fixed Asset Register Ownership (EOI 2.4)
    private String custodian;
    private String department;
    private BigDecimal bookValueBwp;

    private LocationZone recordedZone;

    // Live Observed Location & Status (EOI 2.2 & 2.3)
    private LocationZone observedZone;

    private String lastReaderCode;
    private Integer lastRssi;
    private Instant lastSeenAt;

    private String signalStatus; // ONLINE, WEAK, SIGNAL_LOST
    private String trackingStatus; // IN_PLACE, IN_TRANSIT, UNAUTHORISED_MOVE, REMOVED_FROM_PREMISES, MISSING

    public void prePersistTenant() {
        if (orgId == null || orgId.isBlank()) {
            orgId = TenantContext.getCurrentTenant();
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getOrgId() { return orgId; }
    public void setOrgId(String orgId) { this.orgId = orgId; }

    public String getAssetTag() { return assetTag; }
    public void setAssetTag(String assetTag) { this.assetTag = assetTag; }

    public String getAssetName() { return assetName; }
    public void setAssetName(String assetName) { this.assetName = assetName; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getSerialNumber() { return serialNumber; }
    public void setSerialNumber(String serialNumber) { this.serialNumber = serialNumber; }

    public String getTagType() { return tagType; }
    public void setTagType(String tagType) { this.tagType = tagType; }

    public String getRfidEpc() { return rfidEpc; }
    public void setRfidEpc(String rfidEpc) { this.rfidEpc = rfidEpc; }

    public String getBleBeaconMac() { return bleBeaconMac; }
    public void setBleBeaconMac(String bleBeaconMac) { this.bleBeaconMac = bleBeaconMac; }

    public String getCustodian() { return custodian; }
    public void setCustodian(String custodian) { this.custodian = custodian; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public BigDecimal getBookValueBwp() { return bookValueBwp; }
    public void setBookValueBwp(BigDecimal bookValueBwp) { this.bookValueBwp = bookValueBwp; }

    public LocationZone getRecordedZone() { return recordedZone; }
    public void setRecordedZone(LocationZone recordedZone) { this.recordedZone = recordedZone; }

    public LocationZone getObservedZone() { return observedZone; }
    public void setObservedZone(LocationZone observedZone) { this.observedZone = observedZone; }

    public String getLastReaderCode() { return lastReaderCode; }
    public void setLastReaderCode(String lastReaderCode) { this.lastReaderCode = lastReaderCode; }

    public Integer getLastRssi() { return lastRssi; }
    public void setLastRssi(Integer lastRssi) { this.lastRssi = lastRssi; }

    public Instant getLastSeenAt() { return lastSeenAt; }
    public void setLastSeenAt(Instant lastSeenAt) { this.lastSeenAt = lastSeenAt; }

    public String getSignalStatus() { return signalStatus; }
    public void setSignalStatus(String signalStatus) { this.signalStatus = signalStatus; }

    public String getTrackingStatus() { return trackingStatus; }
    public void setTrackingStatus(String trackingStatus) { this.trackingStatus = trackingStatus; }
}
