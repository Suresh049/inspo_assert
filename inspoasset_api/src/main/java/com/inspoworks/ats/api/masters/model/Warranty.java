package com.inspoworks.ats.api.masters.model;

import java.time.LocalDateTime;
import java.util.List;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Id;
import jakarta.persistence.Transient;
import com.inspoworks.ats.api.base.model.BaseModel;

@Entity
@Table(name = "tbl_warranty")
public class Warranty extends BaseModel {

	private static final long serialVersionUID = 1L;

	@Id
	private String warrantyId;

	private String warrantyName;

	private String warrantyNumber;

	private LocalDateTime expiryDate;

	private Integer durationMonths;   

	private String assetId;

	private String notes;
	 
	@Column(name = "renewal_reminder_days")
    private Integer renewalReminderDays;

	@Transient
	private String status;            // ACTIVE / EXPIRED — computed, not persisted

	@Transient
	private String durationDisplay;   // e.g. "2 Years 6 Months" — computed, not persisted

	@Transient
	private List<WarrantyDocument> attachments;


	@Column(name = "expiry_notified")
	private boolean expiryNotified;
	public boolean isExpiryNotified() { return expiryNotified; }
	public void setExpiryNotified(boolean expiryNotified) { this.expiryNotified = expiryNotified; }
	public String getWarrantyId() { return warrantyId; }
	public void setWarrantyId(String warrantyId) { this.warrantyId = warrantyId; }

	public String getWarrantyName() { return warrantyName; }
	public void setWarrantyName(String warrantyName) { this.warrantyName = warrantyName; }

	public String getWarrantyNumber() { return warrantyNumber; }
	public void setWarrantyNumber(String warrantyNumber) { this.warrantyNumber = warrantyNumber; }

	public LocalDateTime getExpiryDate() { return expiryDate; }
	public void setExpiryDate(LocalDateTime expiryDate) { this.expiryDate = expiryDate; }

	public Integer getDurationMonths() { return durationMonths; }
	public void setDurationMonths(Integer durationMonths) { this.durationMonths = durationMonths; }

	public String getAssetId() { return assetId; }
	public void setAssetId(String assetId) { this.assetId = assetId; }

	public String getNotes() { return notes; }
	public void setNotes(String notes) { this.notes = notes; }

	public String getStatus() { return status; }
	public void setStatus(String status) { this.status = status; }

	public String getDurationDisplay() { return durationDisplay; }
	public void setDurationDisplay(String durationDisplay) { this.durationDisplay = durationDisplay; }

	public List<WarrantyDocument> getAttachments() { return attachments; }
	public void setAttachments(List<WarrantyDocument> attachments) { this.attachments = attachments; }

	public Integer getRenewalReminderDays() { return renewalReminderDays; }
    public void setRenewalReminderDays(Integer renewalReminderDays) { this.renewalReminderDays = renewalReminderDays; }

}