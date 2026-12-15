package com.inspoworks.ats.api.masters.model;

import java.util.Date;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity

@Table(name = "tbl_donate_asset")
public class DonateAsset {

	@Id
	private String id;

	private Date donatedOn;

	private String donateTo;

	private String value;

	private String deductible;

	private String notes;

	private String assetId;

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public Date getDonatedOn() {
		return donatedOn;
	}

	public void setDonatedOn(Date donatedOn) {
		this.donatedOn = donatedOn;
	}

	public String getDonateTo() {
		return donateTo;
	}

	public void setDonateTo(String donateTo) {
		this.donateTo = donateTo;
	}

	public String getValue() {
		return value;
	}

	public void setValue(String value) {
		this.value = value;
	}

	public String getDeductible() {
		return deductible;
	}

	public void setDeductible(String deductible) {
		this.deductible = deductible;
	}

	public String getNotes() {
		return notes;
	}

	public void setNotes(String notes) {
		this.notes = notes;
	}

	public String getAssetId() {
		return assetId;
	}

	public void setAssetId(String assetId) {
		this.assetId = assetId;
	}

	public DonateAsset(String id, Date donatedOn, String donateTo, String value, String deductible, String notes,
			String assetId) {
		super();
		this.id = id;
		this.donatedOn = donatedOn;
		this.donateTo = donateTo;
		this.value = value;
		this.deductible = deductible;
		this.notes = notes;
		this.assetId = assetId;
	}

	public DonateAsset() {
		super();
	}

}
