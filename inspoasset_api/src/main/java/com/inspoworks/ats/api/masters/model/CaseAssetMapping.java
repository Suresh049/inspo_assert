package com.inspoworks.ats.api.masters.model;

import java.util.Date;

import com.inspoworks.ats.api.base.model.BaseModel;
import org.springframework.data.annotation.Transient;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tbl_case_asset_mapping")
public class CaseAssetMapping extends BaseModel {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "id")
	private String id;

	@Column(name = "caseId")
	private String caseId;

	@Column(name = "assetId")
	private String assetId;

	@Column(name = "linkedDate")
	private Date linkedDate;

	@Column(name = "linkedBy")
	private String linkedBy;

	@Column(name = "linkReason")
	private String linkReason;

	@Column(name = "status")
	private String status; // ACTIVE, RELEASED, FORFEITED

		

	@Transient
	private String caseNumber;

	@Transient
	private String caseTitle;

	@Transient
	private String caseType;

	public String getCaseNumber() {
		return caseNumber;
	}

	public void setCaseNumber(String caseNumber) {
		this.caseNumber = caseNumber;
	}

	public String getCaseTitle() {
		return caseTitle;
	}

	public void setCaseTitle(String caseTitle) {
		this.caseTitle = caseTitle;
	}

	public String getCaseType() {
		return caseType;
	}

	public void setCaseType(String caseType) {
		this.caseType = caseType;
	}
	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public String getCaseId() {
		return caseId;
	}

	public void setCaseId(String caseId) {
		this.caseId = caseId;
	}

	public String getAssetId() {
		return assetId;
	}

	public void setAssetId(String assetId) {
		this.assetId = assetId;
	}

	public Date getLinkedDate() {
		return linkedDate;
	}

	public void setLinkedDate(Date linkedDate) {
		this.linkedDate = linkedDate;
	}

	public String getLinkedBy() {
		return linkedBy;
	}

	public void setLinkedBy(String linkedBy) {
		this.linkedBy = linkedBy;
	}

	public String getLinkReason() {
		return linkReason;
	}

	public void setLinkReason(String linkReason) {
		this.linkReason = linkReason;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

}
