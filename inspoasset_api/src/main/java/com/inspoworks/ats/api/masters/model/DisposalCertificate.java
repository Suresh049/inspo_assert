package com.inspoworks.ats.api.masters.model;

import java.util.Date;

import com.inspoworks.ats.api.base.model.BaseModel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tbl_disposal_certificate")
public class DisposalCertificate extends BaseModel {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "certificateId")
	private String certificateId;

	@Column(name = "disposalId")
	private String disposalId;

	@Column(name = "certificateNumber")
	private String certificateNumber;

	@Column(name = "certificateType")
	private String certificateType; // DISPOSAL, DESTRUCTION, TRANSFER, AUCTION

	@Column(name = "issuedDate")
	private Date issuedDate;

	@Column(name = "issuedBy")
	private String issuedBy;

	@Column(name = "certificateDocumentId")
	private String certificateDocumentId;

	@Column(name = "status")
	private String status; // DRAFT, ISSUED, REVOKED

	@Column(name = "notes", length = 2000)
	private String notes;

	public DisposalCertificate() {
		super();
	}

	public String getCertificateId() {
		return certificateId;
	}

	public void setCertificateId(String certificateId) {
		this.certificateId = certificateId;
	}

	public String getDisposalId() {
		return disposalId;
	}

	public void setDisposalId(String disposalId) {
		this.disposalId = disposalId;
	}

	public String getCertificateNumber() {
		return certificateNumber;
	}

	public void setCertificateNumber(String certificateNumber) {
		this.certificateNumber = certificateNumber;
	}

	public String getCertificateType() {
		return certificateType;
	}

	public void setCertificateType(String certificateType) {
		this.certificateType = certificateType;
	}

	public Date getIssuedDate() {
		return issuedDate;
	}

	public void setIssuedDate(Date issuedDate) {
		this.issuedDate = issuedDate;
	}

	public String getIssuedBy() {
		return issuedBy;
	}

	public void setIssuedBy(String issuedBy) {
		this.issuedBy = issuedBy;
	}

	public String getCertificateDocumentId() {
		return certificateDocumentId;
	}

	public void setCertificateDocumentId(String certificateDocumentId) {
		this.certificateDocumentId = certificateDocumentId;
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
