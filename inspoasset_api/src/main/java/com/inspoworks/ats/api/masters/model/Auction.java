package com.inspoworks.ats.api.masters.model;

import java.util.Date;

import com.inspoworks.ats.api.base.model.BaseModel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tbl_auction")
public class Auction extends BaseModel {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "auctionId")
	private String auctionId;

	@Column(name = "auctionNumber")
	private String auctionNumber;

	@Column(name = "auctionName")
	private String auctionName;

	@Column(name = "scheduledDate")
	private Date scheduledDate;

	@Column(name = "startTime")
	private String startTime; // HH:mm format

	@Column(name = "endTime")
	private String endTime; // HH:mm format

	@Column(name = "location")
	private String location;

	@Column(name = "status")
	private String status; // SCHEDULED, IN_PROGRESS, COMPLETED, CANCELLED

	@Column(name = "notes", length = 2000)
	private String notes;

	public Auction() {
		super();
	}

	public Auction(String auctionId, String auctionNumber, String auctionName, Date scheduledDate, String startTime,
			String endTime, String location, String status, String notes) {
		super();
		this.auctionId = auctionId;
		this.auctionNumber = auctionNumber;
		this.auctionName = auctionName;
		this.scheduledDate = scheduledDate;
		this.startTime = startTime;
		this.endTime = endTime;
		this.location = location;
		this.status = status;
		this.notes = notes;
	}

	public String getAuctionId() {
		return auctionId;
	}

	public void setAuctionId(String auctionId) {
		this.auctionId = auctionId;
	}

	public String getAuctionNumber() {
		return auctionNumber;
	}

	public void setAuctionNumber(String auctionNumber) {
		this.auctionNumber = auctionNumber;
	}

	public String getAuctionName() {
		return auctionName;
	}

	public void setAuctionName(String auctionName) {
		this.auctionName = auctionName;
	}

	public Date getScheduledDate() {
		return scheduledDate;
	}

	public void setScheduledDate(Date scheduledDate) {
		this.scheduledDate = scheduledDate;
	}

	public String getStartTime() {
		return startTime;
	}

	public void setStartTime(String startTime) {
		this.startTime = startTime;
	}

	public String getEndTime() {
		return endTime;
	}

	public void setEndTime(String endTime) {
		this.endTime = endTime;
	}

	public String getLocation() {
		return location;
	}

	public void setLocation(String location) {
		this.location = location;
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
