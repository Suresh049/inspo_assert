package com.stanbic.botswana.assetmonitor.model;

import com.stanbic.botswana.assetmonitor.tenant.TenantContext;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "movement_approvals", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"org_id", "pass_number"})
})
public class MovementApproval {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "org_id", length = 64)
    private String orgId = "ORG-STANBIC-BW";

    @Column(name = "pass_number", nullable = false)
    private String passNumber;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "asset_id", nullable = false)
    private FixedAsset asset;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "from_zone_id")
    private LocationZone fromZone;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "to_zone_id", nullable = false)
    private LocationZone toZone;

    private String approvedBy;
    private String reason;
    private Instant validFrom;
    private Instant validUntil;
    private boolean active;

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
