package com.inspoworks.ats.api.masters.model;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

import com.inspoworks.ats.api.base.model.BaseModel;

import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;

@Entity
@Table(name = "tbl_asset_valuation")
public class AssetValuation extends BaseModel {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "valuationId")
	private String valuationId;

	@Column(name = "assetId", nullable = false)
	private String assetId;

	@Column(name = "valuationDate", nullable = false)
	@Temporal(TemporalType.DATE)
	private Date valuationDate;

	@Column(name = "valuationType", nullable = false)
	private String valuationType; // PURCHASE, APPRAISAL, MARKET, INSURED, FORFEITURE, DISPOSAL

	@Column(name = "valuationAmount", nullable = false, precision = 19, scale = 2)
	private BigDecimal valuationAmount;

	@Column(name = "currency")
	private String currency; // default "USD"

	@Column(name = "appraisedBy")
	private String appraisedBy; // appraiser name/company

	@Column(name = "appraiserLicense")
	private String appraiserLicense; // license number if applicable

	@Column(name = "valuationMethod")
	private String valuationMethod; // how valuation was determined

	@Column(name = "valuationNotes", length = 2000)
	private String valuationNotes; // additional details

	@ElementCollection
	@Column(name = "document")
	private List<String> supportingDocuments; // document URLs

	@Column(name = "isCurrent")
	private Boolean isCurrent; // mark current valuation

	@Column(name = "nextValuationDate")
	@Temporal(TemporalType.DATE)
	private Date nextValuationDate; // scheduled revaluation

	public String getValuationId() {
		return valuationId;
	}

	public void setValuationId(String valuationId) {
		this.valuationId = valuationId;
	}

	public String getAssetId() {
		return assetId;
	}

	public void setAssetId(String assetId) {
		this.assetId = assetId;
	}

	public Date getValuationDate() {
		return valuationDate;
	}

	public void setValuationDate(Date valuationDate) {
		this.valuationDate = valuationDate;
	}

	public String getValuationType() {
		return valuationType;
	}

	public void setValuationType(String valuationType) {
		this.valuationType = valuationType;
	}

	public BigDecimal getValuationAmount() {
		return valuationAmount;
	}

	public void setValuationAmount(BigDecimal valuationAmount) {
		this.valuationAmount = valuationAmount;
	}

	public String getCurrency() {
		return currency;
	}

	public void setCurrency(String currency) {
		this.currency = currency;
	}

	public String getAppraisedBy() {
		return appraisedBy;
	}

	public void setAppraisedBy(String appraisedBy) {
		this.appraisedBy = appraisedBy;
	}

	public String getAppraiserLicense() {
		return appraiserLicense;
	}

	public void setAppraiserLicense(String appraiserLicense) {
		this.appraiserLicense = appraiserLicense;
	}

	public String getValuationMethod() {
		return valuationMethod;
	}

	public void setValuationMethod(String valuationMethod) {
		this.valuationMethod = valuationMethod;
	}

	public String getValuationNotes() {
		return valuationNotes;
	}

	public void setValuationNotes(String valuationNotes) {
		this.valuationNotes = valuationNotes;
	}

	public List<String> getSupportingDocuments() {
		return supportingDocuments;
	}

	public void setSupportingDocuments(List<String> supportingDocuments) {
		this.supportingDocuments = supportingDocuments;
	}

	public Boolean getIsCurrent() {
		return isCurrent;
	}

	public void setIsCurrent(Boolean isCurrent) {
		this.isCurrent = isCurrent;
	}

	public Date getNextValuationDate() {
		return nextValuationDate;
	}

	public void setNextValuationDate(Date nextValuationDate) {
		this.nextValuationDate = nextValuationDate;
	}

}
