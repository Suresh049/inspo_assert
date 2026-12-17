package com.stanbic.botswana.assetmonitor.model;

import com.stanbic.botswana.assetmonitor.tenant.TenantContext;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "auctions")
public class Auction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "org_id", length = 64)
    private String orgId = "ORG-STANBIC-BW";

    @Column(nullable = false)
    private String auctionCode;

    @Column(nullable = false)
    private String title;

    private String assetTag;
    private String assetName;
    private BigDecimal reservePriceBwp;
    private BigDecimal highestBidBwp;
    private String winningBidderName;
    private String status = "SCHEDULED"; // SCHEDULED, LIVE, CLOSED, AWARDED, CANCELLED
    private Instant startDate;
    private Instant endDate;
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

    public String getAuctionCode() { return auctionCode; }
    public void setAuctionCode(String auctionCode) { this.auctionCode = auctionCode; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getAssetTag() { return assetTag; }
    public void setAssetTag(String assetTag) { this.assetTag = assetTag; }

    public String getAssetName() { return assetName; }
    public void setAssetName(String assetName) { this.assetName = assetName; }

    public BigDecimal getReservePriceBwp() { return reservePriceBwp; }
    public void setReservePriceBwp(BigDecimal reservePriceBwp) { this.reservePriceBwp = reservePriceBwp; }

    public BigDecimal getHighestBidBwp() { return highestBidBwp; }
    public void setHighestBidBwp(BigDecimal highestBidBwp) { this.highestBidBwp = highestBidBwp; }

    public String getWinningBidderName() { return winningBidderName; }
    public void setWinningBidderName(String winningBidderName) { this.winningBidderName = winningBidderName; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Instant getStartDate() { return startDate; }
    public void setStartDate(Instant startDate) { this.startDate = startDate; }

    public Instant getEndDate() { return endDate; }
    public void setEndDate(Instant endDate) { this.endDate = endDate; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
