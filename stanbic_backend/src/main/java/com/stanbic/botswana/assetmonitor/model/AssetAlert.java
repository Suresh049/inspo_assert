package com.stanbic.botswana.assetmonitor.model;

import com.stanbic.botswana.assetmonitor.tenant.TenantContext;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "asset_alerts")
public class AssetAlert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "org_id", length = 64)
    private String orgId = "ORG-STANBIC-BW";

    @Column(nullable = false)
    private String alertType; // UNAUTHORISED_MOVEMENT, PREMISES_REMOVAL, MISSING_ASSET, SIGNAL_LOSS

    @Column(nullable = false)
    private String severity; // CRITICAL, HIGH, MEDIUM, LOW

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "asset_id", nullable = false)
    private FixedAsset asset;

    private String fromLocation;
    private String toLocation;

    @Column(length = 1000)
    private String message;

    @Column(nullable = false)
    private String status; // OPEN, ACKNOWLEDGED, RESOLVED

    private Instant triggeredAt;
    private Instant resolvedAt;
    private String resolvedBy;
    private String resolutionNotes;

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
