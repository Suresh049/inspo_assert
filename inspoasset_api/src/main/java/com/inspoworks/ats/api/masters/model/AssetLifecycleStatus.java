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
@Table(name = "tbl_asset_lifecycle_status")
public class AssetLifecycleStatus extends BaseModel {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "statusHistoryId")
	private String statusHistoryId;

	@Column(name = "assetId", nullable = false)
	private String assetId;

	@Column(name = "fromStatus")
	private String fromStatus; // previous status

	@Column(name = "toStatus", nullable = false)
	private String toStatus; // new status

	@Column(name = "statusChangeDate", nullable = false)
	@Temporal(TemporalType.DATE)
	private Date statusChangeDate;

	@Column(name = "changedBy")
	private String changedBy; // user ID

	@Column(name = "changeReason", length = 1000)
	private String changeReason; // why status changed

	@Column(name = "supportingDocumentId")
	private String supportingDocumentId; // reference to document

	@Column(name = "notes", length = 2000)
	private String notes;

	public String getStatusHistoryId() {
		return statusHistoryId;
	}

	public void setStatusHistoryId(String statusHistoryId) {
		this.statusHistoryId = statusHistoryId;
	}

	public String getAssetId() {
		return assetId;
	}

	public void setAssetId(String assetId) {
		this.assetId = assetId;
	}

	public String getFromStatus() {
		return fromStatus;
	}

	public void setFromStatus(String fromStatus) {
		this.fromStatus = fromStatus;
	}

	public String getToStatus() {
		return toStatus;
	}

	public void setToStatus(String toStatus) {
		this.toStatus = toStatus;
	}

	public Date getStatusChangeDate() {
		return statusChangeDate;
	}

	public void setStatusChangeDate(Date statusChangeDate) {
		this.statusChangeDate = statusChangeDate;
	}

	public String getChangedBy() {
		return changedBy;
	}

	public void setChangedBy(String changedBy) {
		this.changedBy = changedBy;
	}

	public String getChangeReason() {
		return changeReason;
	}

	public void setChangeReason(String changeReason) {
		this.changeReason = changeReason;
	}

	public String getSupportingDocumentId() {
		return supportingDocumentId;
	}

	public void setSupportingDocumentId(String supportingDocumentId) {
		this.supportingDocumentId = supportingDocumentId;
	}

	public String getNotes() {
		return notes;
	}

	public void setNotes(String notes) {
		this.notes = notes;
	}

}
