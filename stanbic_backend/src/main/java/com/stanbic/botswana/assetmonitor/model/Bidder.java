package com.stanbic.botswana.assetmonitor.model;

import com.stanbic.botswana.assetmonitor.tenant.TenantContext;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "bidders")
public class Bidder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "org_id", length = 64)
    private String orgId = "ORG-STANBIC-BW";

    @Column(nullable = false)
    private String bidderCode;

    @Column(nullable = false)
    private String fullName;

    private String companyName;
    private String email;
    private String phoneNo;
    private String nationalIdOrRegNo;
    private String assetTag;
    private BigDecimal bidAmountBwp;
    private String status = "REGISTERED"; // REGISTERED, VERIFIED, WINNING, REJECTED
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

    public String getBidderCode() { return bidderCode; }
    public void setBidderCode(String bidderCode) { this.bidderCode = bidderCode; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhoneNo() { return phoneNo; }
    public void setPhoneNo(String phoneNo) { this.phoneNo = phoneNo; }

    public String getNationalIdOrRegNo() { return nationalIdOrRegNo; }
    public void setNationalIdOrRegNo(String nationalIdOrRegNo) { this.nationalIdOrRegNo = nationalIdOrRegNo; }

    public String getAssetTag() { return assetTag; }
    public void setAssetTag(String assetTag) { this.assetTag = assetTag; }

    public BigDecimal getBidAmountBwp() { return bidAmountBwp; }
    public void setBidAmountBwp(BigDecimal bidAmountBwp) { this.bidAmountBwp = bidAmountBwp; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
