package com.inspoworks.ats.api.masters.model;

import java.math.BigDecimal;
import java.util.Date;

import com.inspoworks.ats.api.base.model.BaseModel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tbl_bid")
public class Bid extends BaseModel {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "bidId")
	private String bidId;

	@Column(name = "lotId")
	private String lotId;

	@Column(name = "bidderId")
	private String bidderId;

	@Column(name = "bidAmount", precision = 18, scale = 2)
	private BigDecimal bidAmount;

	@Column(name = "bidTime")
	private Date bidTime;

	@Column(name = "status")
	private String status; // ACTIVE, WITHDRAWN, WINNING, OUTBID

	@Column(name = "notes", length = 2000)
	private String notes;

	public Bid() {
		super();
	}

	public Bid(String bidId, String lotId, String bidderId, BigDecimal bidAmount, Date bidTime, String status,
			String notes) {
		super();
		this.bidId = bidId;
		this.lotId = lotId;
		this.bidderId = bidderId;
		this.bidAmount = bidAmount;
		this.bidTime = bidTime;
		this.status = status;
		this.notes = notes;
	}

	public String getBidId() {
		return bidId;
	}

	public void setBidId(String bidId) {
		this.bidId = bidId;
	}

	public String getLotId() {
		return lotId;
	}

	public void setLotId(String lotId) {
		this.lotId = lotId;
	}

	public String getBidderId() {
		return bidderId;
	}

	public void setBidderId(String bidderId) {
		this.bidderId = bidderId;
	}

	public BigDecimal getBidAmount() {
		return bidAmount;
	}

	public void setBidAmount(BigDecimal bidAmount) {
		this.bidAmount = bidAmount;
	}

	public Date getBidTime() {
		return bidTime;
	}

	public void setBidTime(Date bidTime) {
		this.bidTime = bidTime;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public String getNotes() {
		return notes;
	}

	public void setNotes(String notes) {
		this.notes = notes;
	}

}
