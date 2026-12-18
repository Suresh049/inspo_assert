package com.stanbic.botswana.assetmonitor.tenant.model;

import com.stanbic.botswana.assetmonitor.platform.multitenancy.TenantContext;
import java.math.BigDecimal;
import java.time.Instant;

public class OperationalRecord {

    private Long id;

    private String orgId = "ORG-STANBIC-BW";

    private String recordType; // INCIDENT, MAINTENANCE, CONTRACT, INSURANCE, DISPOSAL, CUSTODY_TRANSFER, AUDIT_INSPECTION

    private String referenceNo;

    private String assetTag;
    private String assetName;
    private String title;

    private String description;

    private String partyOrVendor; // Vendor, Insurer, Custodian, Inspector
    private String status; // OPEN, IN_PROGRESS, ACTIVE, COMPLETED, DISPOSED, EXPIRING_SOON
    private BigDecimal amountBwp;
    private Instant recordDate;
    private Instant dueDate;

    public void prePersistTenant() {
        if (orgId == null || orgId.isBlank()) {
            orgId = TenantContext.getCurrentTenant();
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getOrgId() { return orgId; }
    public void setOrgId(String orgId) { this.orgId = orgId; }

    public String getRecordType() { return recordType; }
    public void setRecordType(String recordType) { this.recordType = recordType; }

    public String getReferenceNo() { return referenceNo; }
    public void setReferenceNo(String referenceNo) { this.referenceNo = referenceNo; }

    public String getAssetTag() { return assetTag; }
    public void setAssetTag(String assetTag) { this.assetTag = assetTag; }

    public String getAssetName() { return assetName; }
    public void setAssetName(String assetName) { this.assetName = assetName; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getPartyOrVendor() { return partyOrVendor; }
    public void setPartyOrVendor(String partyOrVendor) { this.partyOrVendor = partyOrVendor; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public BigDecimal getAmountBwp() { return amountBwp; }
    public void setAmountBwp(BigDecimal amountBwp) { this.amountBwp = amountBwp; }

    public Instant getRecordDate() { return recordDate; }
    public void setRecordDate(Instant recordDate) { this.recordDate = recordDate; }

    public Instant getDueDate() { return dueDate; }
    public void setDueDate(Instant dueDate) { this.dueDate = dueDate; }
}
