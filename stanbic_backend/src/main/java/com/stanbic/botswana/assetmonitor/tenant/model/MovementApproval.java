package com.stanbic.botswana.assetmonitor.tenant.model;

import com.stanbic.botswana.assetmonitor.platform.multitenancy.TenantContext;
import java.time.Instant;

public class MovementApproval {

    private Long id;

    private String orgId = "ORG-STANBIC-BW";

    private String passNumber;

    private FixedAsset asset;

    private LocationZone fromZone;

    private LocationZone toZone;

    private String approvedBy;
    private String reason;
    private Instant validFrom;
    private Instant validUntil;
    private boolean active;

    public void prePersistTenant() {
        if (orgId == null || orgId.isBlank()) {
            orgId = TenantContext.getCurrentTenant();
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getOrgId() { return orgId; }
    public void setOrgId(String orgId) { this.orgId = orgId; }

    public String getPassNumber() { return passNumber; }
    public void setPassNumber(String passNumber) { this.passNumber = passNumber; }

    public FixedAsset getAsset() { return asset; }
    public void setAsset(FixedAsset asset) { this.asset = asset; }

    public LocationZone getFromZone() { return fromZone; }
    public void setFromZone(LocationZone fromZone) { this.fromZone = fromZone; }

    public LocationZone getToZone() { return toZone; }
    public void setToZone(LocationZone toZone) { this.toZone = toZone; }

    public String getApprovedBy() { return approvedBy; }
    public void setApprovedBy(String approvedBy) { this.approvedBy = approvedBy; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public Instant getValidFrom() { return validFrom; }
    public void setValidFrom(Instant validFrom) { this.validFrom = validFrom; }

    public Instant getValidUntil() { return validUntil; }
    public void setValidUntil(Instant validUntil) { this.validUntil = validUntil; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
