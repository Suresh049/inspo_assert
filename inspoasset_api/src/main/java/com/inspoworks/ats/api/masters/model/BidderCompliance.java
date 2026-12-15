package com.inspoworks.ats.api.masters.model;

import java.util.Date;

import com.inspoworks.ats.api.base.model.BaseModel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

@Entity
@Table(name = "tbl_bidder_compliance")
public class BidderCompliance extends BaseModel {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "complianceId")
	private String complianceId;

	@Column(name = "bidderId")
	private String bidderId;

	@Column(name = "checkType")
	private String checkType; // BACKGROUND_CHECK, TAX_CLEARANCE, LICENSE_VERIFICATION

	@Column(name = "checkDate")
	private Date checkDate;

	@Column(name = "status")
	private String status; // PASSED, FAILED, PENDING

	@Column(name = "expiryDate")
	private Date expiryDate;

	@Column(name = "verifiedBy")
	private String verifiedBy;

	@Column(name = "notes", length = 2000)
	private String notes;

	@Transient
	private String verifiedByName;

	public String getVerifiedByName() {
		return verifiedByName;
	}

	public void setVerifiedByName(String verifiedByName) {
		this.verifiedByName = verifiedByName;
	}
	public BidderCompliance() {
		super();
	}

	public BidderCompliance(String complianceId, String bidderId, String checkType, Date checkDate, String status,
			Date expiryDate, String verifiedBy, String notes) {
		super();
		this.complianceId = complianceId;
		this.bidderId = bidderId;
		this.checkType = checkType;
		this.checkDate = checkDate;
		this.status = status;
		this.expiryDate = expiryDate;
		this.verifiedBy = verifiedBy;
		this.notes = notes;
	}

	public String getComplianceId() {
		return complianceId;
	}

	public void setComplianceId(String complianceId) {
		this.complianceId = complianceId;
	}

	public String getBidderId() {
		return bidderId;
	}

	public void setBidderId(String bidderId) {
		this.bidderId = bidderId;
	}

	public String getCheckType() {
		return checkType;
	}

	public void setCheckType(String checkType) {
		this.checkType = checkType;
	}

	public Date getCheckDate() {
		return checkDate;
	}

	public void setCheckDate(Date checkDate) {
		this.checkDate = checkDate;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public Date getExpiryDate() {
		return expiryDate;
	}

	public void setExpiryDate(Date expiryDate) {
		this.expiryDate = expiryDate;
	}

	public String getVerifiedBy() {
		return verifiedBy;
	}

	public void setVerifiedBy(String verifiedBy) {
		this.verifiedBy = verifiedBy;
	}

	public String getNotes() {
		return notes;
	}

	public void setNotes(String notes) {
		this.notes = notes;
	}

}
