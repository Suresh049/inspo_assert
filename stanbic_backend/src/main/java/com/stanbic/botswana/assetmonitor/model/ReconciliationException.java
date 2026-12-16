package com.stanbic.botswana.assetmonitor.model;

import com.stanbic.botswana.assetmonitor.tenant.TenantContext;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "reconciliation_exceptions")
public class ReconciliationException {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "org_id", length = 64)
    private String orgId = "ORG-STANBIC-BW";

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "asset_id", nullable = false)
    private FixedAsset asset;

    @Column(nullable = false)
    private String exceptionType; // LOCATION_MISMATCH, CUSTODIAN_MISMATCH, SIGNAL_TIMEOUT, PREMISES_BREACH

    private String recordedLocation;
    private String observedLocation;
    private String recordedCustodian;
    private String recordedDepartment;

    @Column(nullable = false)
    private String status; // OPEN, UNDER_INVESTIGATION, RESOLVED

    private Instant detectedAt;
    private Instant resolvedAt;
    private String investigator;
    private String resolutionAction; // UPDATE_REGISTER, RETURN_ASSET, MARK_LOST, FALSE_POSITIVE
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

    public FixedAsset getAsset() { return asset; }
    public void setAsset(FixedAsset asset) { this.asset = asset; }

    public String getExceptionType() { return exceptionType; }
    public void setExceptionType(String exceptionType) { this.exceptionType = exceptionType; }

    public String getRecordedLocation() { return recordedLocation; }
    public void setRecordedLocation(String recordedLocation) { this.recordedLocation = recordedLocation; }

    public String getObservedLocation() { return observedLocation; }
    public void setObservedLocation(String observedLocation) { this.observedLocation = observedLocation; }

    public String getRecordedCustodian() { return recordedCustodian; }
    public void setRecordedCustodian(String recordedCustodian) { this.recordedCustodian = recordedCustodian; }

    public String getRecordedDepartment() { return recordedDepartment; }
    public void setRecordedDepartment(String recordedDepartment) { this.recordedDepartment = recordedDepartment; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Instant getDetectedAt() { return detectedAt; }
    public void setDetectedAt(Instant detectedAt) { this.detectedAt = detectedAt; }

    public Instant getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(Instant resolvedAt) { this.resolvedAt = resolvedAt; }

    public String getInvestigator() { return investigator; }
    public void setInvestigator(String investigator) { this.investigator = investigator; }

    public String getResolutionAction() { return resolutionAction; }
    public void setResolutionAction(String resolutionAction) { this.resolutionAction = resolutionAction; }

    public String getResolutionNotes() { return resolutionNotes; }
    public void setResolutionNotes(String resolutionNotes) { this.resolutionNotes = resolutionNotes; }
}
