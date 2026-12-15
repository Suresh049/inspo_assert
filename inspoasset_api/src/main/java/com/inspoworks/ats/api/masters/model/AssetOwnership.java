package com.inspoworks.ats.api.masters.model;

import java.util.Date;

import com.inspoworks.ats.api.base.model.BaseModel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;

@Entity
@Table(name = "tbl_asset_ownership")
public class AssetOwnership extends BaseModel {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "ownershipId")
	private String ownershipId;

	@Column(name = "assetId", nullable = false)
	private String assetId;

	@Column(name = "ownershipType", nullable = false)
	private String ownershipType;

	@Column(name = "ownerId")
	private String ownerId;

	@Column(name = "ownerName")
	private String ownerName;

	@Column(name = "ownershipStartDate", nullable = false)
	@Temporal(TemporalType.DATE)
	private Date ownershipStartDate;

	@Column(name = "ownershipEndDate")
	@Temporal(TemporalType.DATE)
	private Date ownershipEndDate;

	@Column(name = "ownershipDocumentId")
	private String ownershipDocumentId;

	@Column(name = "legalStatus")
	private String legalStatus;

	@Column(name = "isCurrent")
	private Boolean isCurrent;

	@Column(name = "transferReason", length = 1000)
	private String transferReason;

	@Column(name = "notes", length = 2000)
	private String notes;

	public String getOwnershipId() {
		return ownershipId;
	}

	public void setOwnershipId(String ownershipId) {
		this.ownershipId = ownershipId;
	}

	public String getAssetId() {
		return assetId;
	}

	public void setAssetId(String assetId) {
		this.assetId = assetId;
	}

	public String getOwnershipType() {
		return ownershipType;
	}

	public void setOwnershipType(String ownershipType) {
		this.ownershipType = ownershipType;
	}

	public String getOwnerId() {
		return ownerId;
	}

	public void setOwnerId(String ownerId) {
		this.ownerId = ownerId;
	}

	public String getOwnerName() {
		return ownerName;
	}

	public void setOwnerName(String ownerName) {
		this.ownerName = ownerName;
	}

	public Date getOwnershipStartDate() {
		return ownershipStartDate;
	}

	public void setOwnershipStartDate(Date ownershipStartDate) {
		this.ownershipStartDate = ownershipStartDate;
	}

	public Date getOwnershipEndDate() {
		return ownershipEndDate;
	}

	public void setOwnershipEndDate(Date ownershipEndDate) {
		this.ownershipEndDate = ownershipEndDate;
	}

	public String getOwnershipDocumentId() {
		return ownershipDocumentId;
	}

	public void setOwnershipDocumentId(String ownershipDocumentId) {
		this.ownershipDocumentId = ownershipDocumentId;
	}

	public String getLegalStatus() {
		return legalStatus;
	}

	public void setLegalStatus(String legalStatus) {
		this.legalStatus = legalStatus;
	}

	public Boolean getIsCurrent() {
		return isCurrent;
	}

	public void setIsCurrent(Boolean isCurrent) {
		this.isCurrent = isCurrent;
	}

	public String getTransferReason() {
		return transferReason;
	}

	public void setTransferReason(String transferReason) {
		this.transferReason = transferReason;
	}

	public String getNotes() {
		return notes;
	}

	public void setNotes(String notes) {
		this.notes = notes;
	}

}
