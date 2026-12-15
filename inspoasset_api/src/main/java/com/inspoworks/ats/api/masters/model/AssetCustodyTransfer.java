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
@Table(name = "tbl_asset_custody_transfer")
public class AssetCustodyTransfer extends BaseModel {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "transferId")
	private String transferId;

	@Column(name = "assetId", nullable = false)
	private String assetId;

	@Column(name = "transferDate", nullable = false)
	@Temporal(TemporalType.DATE)
	private Date transferDate;

	@Column(name = "fromCustodian")
	private String fromCustodian;

	@Column(name = "fromCustodianName")
	private String fromCustodianName;

	@Column(name = "toCustodian")
	private String toCustodian;

	@Column(name = "toCustodianName")
	private String toCustodianName;

	@Column(name = "transferReason", length = 1000)
	private String transferReason;

	@Column(name = "locationFrom")
	private String locationFrom;

	@Column(name = "locationTo")
	private String locationTo;

	@Column(name = "conditionAtTransfer")
	private String conditionAtTransfer;

	@Column(name = "witnessName")
	private String witnessName;

	@Column(name = "witnessSignature")
	private String witnessSignature;

	@Column(name = "transferDocumentId")
	private String transferDocumentId;

	@Column(name = "notes", length = 2000)
	private String notes;

	public String getTransferId() {
		return transferId;
	}

	public void setTransferId(String transferId) {
		this.transferId = transferId;
	}

	public String getAssetId() {
		return assetId;
	}

	public void setAssetId(String assetId) {
		this.assetId = assetId;
	}

	public Date getTransferDate() {
		return transferDate;
	}

	public void setTransferDate(Date transferDate) {
		this.transferDate = transferDate;
	}

	public String getFromCustodian() {
		return fromCustodian;
	}

	public void setFromCustodian(String fromCustodian) {
		this.fromCustodian = fromCustodian;
	}

	public String getFromCustodianName() {
		return fromCustodianName;
	}

	public void setFromCustodianName(String fromCustodianName) {
		this.fromCustodianName = fromCustodianName;
	}

	public String getToCustodian() {
		return toCustodian;
	}

	public void setToCustodian(String toCustodian) {
		this.toCustodian = toCustodian;
	}

	public String getToCustodianName() {
		return toCustodianName;
	}

	public void setToCustodianName(String toCustodianName) {
		this.toCustodianName = toCustodianName;
	}

	public String getTransferReason() {
		return transferReason;
	}

	public void setTransferReason(String transferReason) {
		this.transferReason = transferReason;
	}

	public String getLocationFrom() {
		return locationFrom;
	}

	public void setLocationFrom(String locationFrom) {
		this.locationFrom = locationFrom;
	}

	public String getLocationTo() {
		return locationTo;
	}

	public void setLocationTo(String locationTo) {
		this.locationTo = locationTo;
	}

	public String getConditionAtTransfer() {
		return conditionAtTransfer;
	}

	public void setConditionAtTransfer(String conditionAtTransfer) {
		this.conditionAtTransfer = conditionAtTransfer;
	}

	public String getWitnessName() {
		return witnessName;
	}

	public void setWitnessName(String witnessName) {
		this.witnessName = witnessName;
	}

	public String getWitnessSignature() {
		return witnessSignature;
	}

	public void setWitnessSignature(String witnessSignature) {
		this.witnessSignature = witnessSignature;
	}

	public String getTransferDocumentId() {
		return transferDocumentId;
	}

	public void setTransferDocumentId(String transferDocumentId) {
		this.transferDocumentId = transferDocumentId;
	}

	public String getNotes() {
		return notes;
	}

	public void setNotes(String notes) {
		this.notes = notes;
	}

}
