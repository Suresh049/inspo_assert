package com.stanbic.botswana.assetmonitor.tenant.model;

import com.stanbic.botswana.assetmonitor.platform.multitenancy.TenantContext;
import java.time.Instant;

public class AssetAlert {

    private Long id;

    private String orgId = "ORG-STANBIC-BW";

    private String alertType; // UNAUTHORISED_MOVEMENT, PREMISES_REMOVAL, MISSING_ASSET, SIGNAL_LOSS

    private String severity; // CRITICAL, HIGH, MEDIUM, LOW

    private FixedAsset asset;

    private String fromLocation;
    private String toLocation;

    private String message;

    private String status; // OPEN, ACKNOWLEDGED, RESOLVED

    private Instant triggeredAt;
    private Instant resolvedAt;
    private String resolvedBy;
    private String resolutionNotes;

    public void prePersistTenant() {
        if (orgId == null || orgId.isBlank()) {
            orgId = TenantContext.getCurrentTenant();
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getOrgId() { return orgId; }
    public void setOrgId(String orgId) { this.orgId = orgId; }

    public String getAlertType() { return alertType; }
    public void setAlertType(String alertType) { this.alertType = alertType; }

    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }

    public FixedAsset getAsset() { return asset; }
    public void setAsset(FixedAsset asset) { this.asset = asset; }

    public String getFromLocation() { return fromLocation; }
    public void setFromLocation(String fromLocation) { this.fromLocation = fromLocation; }

    public String getToLocation() { return toLocation; }
    public void setToLocation(String toLocation) { this.toLocation = toLocation; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Instant getTriggeredAt() { return triggeredAt; }
    public void setTriggeredAt(Instant triggeredAt) { this.triggeredAt = triggeredAt; }

    public Instant getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(Instant resolvedAt) { this.resolvedAt = resolvedAt; }

    public String getResolvedBy() { return resolvedBy; }
    public void setResolvedBy(String resolvedBy) { this.resolvedBy = resolvedBy; }

    public String getResolutionNotes() { return resolutionNotes; }
    public void setResolutionNotes(String resolutionNotes) { this.resolutionNotes = resolutionNotes; }
}
