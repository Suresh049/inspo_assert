package com.inspoworks.ats.api.masters.model;

import java.math.BigDecimal;

import com.inspoworks.ats.api.base.model.BaseModel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tbl_auction_lot")
public class AuctionLot extends BaseModel {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "lotId")
	private String lotId;

	@Column(name = "auctionId")
	private String auctionId;

	@Column(name = "lotNumber")
	private String lotNumber;

	@Column(name = "assetId")
	private String assetId;

	@Column(name = "startingBid", precision = 18, scale = 2)
	private BigDecimal startingBid;

	@Column(name = "reservePrice", precision = 18, scale = 2)
	private BigDecimal reservePrice;

	@Column(name = "currentBid", precision = 18, scale = 2)
	private BigDecimal currentBid;

	@Column(name = "status")
	private String status; // PENDING, ACTIVE, SOLD, UNSOLD, WITHDRAWN

	@Column(name = "description", length = 2000)
	private String description;

	@Column(name = "notes", length = 2000)
	private String notes;

	public AuctionLot() {
		super();
	}

	public AuctionLot(String lotId, String auctionId, String lotNumber, String assetId, BigDecimal startingBid,
			BigDecimal reservePrice, BigDecimal currentBid, String status, String description, String notes) {
		super();
		this.lotId = lotId;
		this.auctionId = auctionId;
		this.lotNumber = lotNumber;
		this.assetId = assetId;
		this.startingBid = startingBid;
		this.reservePrice = reservePrice;
		this.currentBid = currentBid;
		this.status = status;
		this.description = description;
		this.notes = notes;
	}

	public String getLotId() {
		return lotId;
	}

	public void setLotId(String lotId) {
		this.lotId = lotId;
	}

	public String getAuctionId() {
		return auctionId;
	}

	public void setAuctionId(String auctionId) {
		this.auctionId = auctionId;
	}

	public String getLotNumber() {
		return lotNumber;
	}

	public void setLotNumber(String lotNumber) {
		this.lotNumber = lotNumber;
	}

	public String getAssetId() {
		return assetId;
	}

	public void setAssetId(String assetId) {
		this.assetId = assetId;
	}

	public BigDecimal getStartingBid() {
		return startingBid;
	}

	public void setStartingBid(BigDecimal startingBid) {
		this.startingBid = startingBid;
	}

	public BigDecimal getReservePrice() {
		return reservePrice;
	}

	public void setReservePrice(BigDecimal reservePrice) {
		this.reservePrice = reservePrice;
	}

	public BigDecimal getCurrentBid() {
		return currentBid;
	}

	public void setCurrentBid(BigDecimal currentBid) {
		this.currentBid = currentBid;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public String getNotes() {
		return notes;
	}

	public void setNotes(String notes) {
		this.notes = notes;
	}

}
