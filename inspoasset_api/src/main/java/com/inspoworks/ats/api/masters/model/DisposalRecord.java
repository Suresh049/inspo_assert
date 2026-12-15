package com.inspoworks.ats.api.masters.model;

import java.math.BigDecimal;
import java.util.Date;

import com.inspoworks.ats.api.base.model.BaseModel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tbl_disposal_record")
public class DisposalRecord extends BaseModel {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "disposalId")
	private String disposalId;

	@Column(name = "assetId")
	private String assetId;

	@Column(name = "disposalMethodId")
	private String disposalMethodId;

	@Column(name = "disposalDate")
	private Date disposalDate;

	@Column(name = "disposalStatus")
	private String disposalStatus; // PENDING, IN_PROGRESS, COMPLETED, CANCELLED

	@Column(name = "disposedTo", length = 500)
	private String disposedTo;

	@Column(name = "recoveredValue", precision = 18, scale = 2)
	private BigDecimal recoveredValue;

	@Column(name = "estimatedValue", precision = 18, scale = 2)
	private BigDecimal estimatedValue;

	@Column(name = "variance", precision = 18, scale = 2)
	private BigDecimal variance;

	@Column(name = "certificationNumber")
	private String certificationNumber;

	@Column(name = "certifiedBy")
	private String certifiedBy;

	@Column(name = "certificationDate")
	private Date certificationDate;

	@Column(name = "certificateDocumentId")
	private String certificateDocumentId;

	@Column(name = "notes", length = 2000)
	private String notes;

	// For auction disposal
	@Column(name = "auctionId")
	private String auctionId;

	@Column(name = "lotId")
	private String lotId;

	@Column(name = "winningBidderId")
	private String winningBidderId;

	@Column(name = "winningBidAmount", precision = 18, scale = 2)
	private BigDecimal winningBidAmount;

	// For transfer disposal
	@Column(name = "transferTo", length = 500)
	private String transferTo;

	@Column(name = "transferReason", length = 1000)
	private String transferReason;

	// For destruction disposal
	@Column(name = "destructionMethod", length = 200)
	private String destructionMethod;

	@Column(name = "destructionWitness", length = 200)
	private String destructionWitness;

	@Column(name = "destructionCertificate", length = 500)
	private String destructionCertificate;

	public DisposalRecord() {
		super();
	}

	public String getDisposalId() {
		return disposalId;
	}

	public void setDisposalId(String disposalId) {
		this.disposalId = disposalId;
	}

	public String getAssetId() {
		return assetId;
	}

	public void setAssetId(String assetId) {
		this.assetId = assetId;
	}

	public String getDisposalMethodId() {
		return disposalMethodId;
	}

	public void setDisposalMethodId(String disposalMethodId) {
		this.disposalMethodId = disposalMethodId;
	}

	public Date getDisposalDate() {
		return disposalDate;
	}

	public void setDisposalDate(Date disposalDate) {
		this.disposalDate = disposalDate;
	}

	public String getDisposalStatus() {
		return disposalStatus;
	}

	public void setDisposalStatus(String disposalStatus) {
		this.disposalStatus = disposalStatus;
	}

	public String getDisposedTo() {
		return disposedTo;
	}

	public void setDisposedTo(String disposedTo) {
		this.disposedTo = disposedTo;
	}

	public BigDecimal getRecoveredValue() {
		return recoveredValue;
	}

	public void setRecoveredValue(BigDecimal recoveredValue) {
		this.recoveredValue = recoveredValue;
	}

	public BigDecimal getEstimatedValue() {
		return estimatedValue;
	}

	public void setEstimatedValue(BigDecimal estimatedValue) {
		this.estimatedValue = estimatedValue;
	}

	public BigDecimal getVariance() {
		return variance;
	}

	public void setVariance(BigDecimal variance) {
		this.variance = variance;
	}

	public String getCertificationNumber() {
		return certificationNumber;
	}

	public void setCertificationNumber(String certificationNumber) {
		this.certificationNumber = certificationNumber;
	}

	public String getCertifiedBy() {
		return certifiedBy;
	}

	public void setCertifiedBy(String certifiedBy) {
		this.certifiedBy = certifiedBy;
	}

	public Date getCertificationDate() {
		return certificationDate;
	}

	public void setCertificationDate(Date certificationDate) {
		this.certificationDate = certificationDate;
	}

	public String getCertificateDocumentId() {
		return certificateDocumentId;
	}

	public void setCertificateDocumentId(String certificateDocumentId) {
		this.certificateDocumentId = certificateDocumentId;
	}

	public String getNotes() {
		return notes;
	}

	public void setNotes(String notes) {
		this.notes = notes;
	}

	public String getAuctionId() {
		return auctionId;
	}

	public void setAuctionId(String auctionId) {
		this.auctionId = auctionId;
	}

	public String getLotId() {
		return lotId;
	}

	public void setLotId(String lotId) {
		this.lotId = lotId;
	}

	public String getWinningBidderId() {
		return winningBidderId;
	}

	public void setWinningBidderId(String winningBidderId) {
		this.winningBidderId = winningBidderId;
	}

	public BigDecimal getWinningBidAmount() {
		return winningBidAmount;
	}

	public void setWinningBidAmount(BigDecimal winningBidAmount) {
		this.winningBidAmount = winningBidAmount;
	}

	public String getTransferTo() {
		return transferTo;
	}

	public void setTransferTo(String transferTo) {
		this.transferTo = transferTo;
	}

	public String getTransferReason() {
		return transferReason;
	}

	public void setTransferReason(String transferReason) {
		this.transferReason = transferReason;
	}

	public String getDestructionMethod() {
		return destructionMethod;
	}

	public void setDestructionMethod(String destructionMethod) {
		this.destructionMethod = destructionMethod;
	}

	public String getDestructionWitness() {
		return destructionWitness;
	}

	public void setDestructionWitness(String destructionWitness) {
		this.destructionWitness = destructionWitness;
	}

	public String getDestructionCertificate() {
		return destructionCertificate;
	}

	public void setDestructionCertificate(String destructionCertificate) {
		this.destructionCertificate = destructionCertificate;
	}

}
