package com.inspoworks.ats.api.masters.model;

import java.util.Date;

import com.inspoworks.ats.api.base.model.BaseModel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tbl_legal_basis")
public class LegalBasis extends BaseModel {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "legalBasisId")
	private String legalBasisId;

	@Column(name = "caseId")
	private String caseId;

	@Column(name = "basisType")
	private String basisType; // WARRANT, COURT_ORDER, FORFEITURE_RULING, SEIZURE_ORDER, CUSTOM

	@Column(name = "basisTypeCustom")
	private String basisTypeCustom;

	@Column(name = "documentNumber")
	private String documentNumber;

	@Column(name = "issuedDate")
	private Date issuedDate;

	@Column(name = "issuedBy")
	private String issuedBy;

	@Column(name = "expiryDate")
	private Date expiryDate;

	@Column(name = "description")
	private String description;

	@Column(name = "isActive")
	private Boolean isActive;

	public String getLegalBasisId() {
		return legalBasisId;
	}

	public void setLegalBasisId(String legalBasisId) {
		this.legalBasisId = legalBasisId;
	}

	public String getCaseId() {
		return caseId;
	}

	public void setCaseId(String caseId) {
		this.caseId = caseId;
	}

	public String getBasisType() {
		return basisType;
	}

	public void setBasisType(String basisType) {
		this.basisType = basisType;
	}

	public String getBasisTypeCustom() {
		return basisTypeCustom;
	}

	public void setBasisTypeCustom(String basisTypeCustom) {
		this.basisTypeCustom = basisTypeCustom;
	}

	public String getDocumentNumber() {
		return documentNumber;
	}

	public void setDocumentNumber(String documentNumber) {
		this.documentNumber = documentNumber;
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

	public Date getExpiryDate() {
		return expiryDate;
	}

	public void setExpiryDate(Date expiryDate) {
		this.expiryDate = expiryDate;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public Boolean getIsActive() {
		return isActive;
	}

	public void setIsActive(Boolean isActive) {
		this.isActive = isActive;
	}

}
