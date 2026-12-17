package com.stanbic.botswana.assetmonitor.model;

import com.stanbic.botswana.assetmonitor.tenant.TenantContext;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "insurance_policies")
public class InsurancePolicy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "org_id", length = 64)
    private String orgId = "ORG-STANBIC-BW";

    @Column(nullable = false)
    private String policyNumber;

    @Column(nullable = false)
    private String insurerName;

    private String coverageType; // ALL_RISK, THEFT_FIRE, TRANSIT, LIABILITY
    private String assetTag;
    private String assetName;
    private BigDecimal insuredValueBwp;
    private BigDecimal premiumBwp;
    private String status = "ACTIVE"; // ACTIVE, EXPIRING_SOON, EXPIRED, CLAIMED, CANCELLED
    private Instant startDate;
    private Instant expiryDate;
    private Instant createdAt = Instant.now();

    @PrePersist
    public void prePersistTenant() {
        if (orgId == null || orgId.isBlank()) {
            orgId = TenantContext.getCurrentTenant();
        }
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getOrgId() { return orgId; }
    public void setOrgId(String orgId) { this.orgId = orgId; }

    public String getPolicyNumber() { return policyNumber; }
    public void setPolicyNumber(String policyNumber) { this.policyNumber = policyNumber; }

    public String getInsurerName() { return insurerName; }
    public void setInsurerName(String insurerName) { this.insurerName = insurerName; }

    public String getCoverageType() { return coverageType; }
    public void setCoverageType(String coverageType) { this.coverageType = coverageType; }

    public String getAssetTag() { return assetTag; }
    public void setAssetTag(String assetTag) { this.assetTag = assetTag; }

    public String getAssetName() { return assetName; }
    public void setAssetName(String assetName) { this.assetName = assetName; }

    public BigDecimal getInsuredValueBwp() { return insuredValueBwp; }
    public void setInsuredValueBwp(BigDecimal insuredValueBwp) { this.insuredValueBwp = insuredValueBwp; }

    public BigDecimal getPremiumBwp() { return premiumBwp; }
    public void setPremiumBwp(BigDecimal premiumBwp) { this.premiumBwp = premiumBwp; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Instant getStartDate() { return startDate; }
    public void setStartDate(Instant startDate) { this.startDate = startDate; }

    public Instant getExpiryDate() { return expiryDate; }
    public void setExpiryDate(Instant expiryDate) { this.expiryDate = expiryDate; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
