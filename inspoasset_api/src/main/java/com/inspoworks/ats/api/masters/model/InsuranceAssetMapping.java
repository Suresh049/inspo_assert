package com.inspoworks.ats.api.masters.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Id;
import com.inspoworks.ats.api.base.model.BaseModel;

@Entity
@Table(name = "tbl_insurance_asset_mapping")
public class InsuranceAssetMapping extends BaseModel {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "id")
	private String id;

	@Column(name = "insuranceId")
	private String insuranceId;

	@Column(name = "assetId")
	private String assetId;

	@Column(name = "expiry_notified")
	private boolean expiryNotified;
	public boolean isExpiryNotified() { return expiryNotified; }
	public void setExpiryNotified(boolean expiryNotified) { this.expiryNotified = expiryNotified; }
	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public String getInsuranceId() {
		return insuranceId;
	}

	public String getAssetId() {
		return assetId;
	}

	public void setAssetId(String assetId) {
		this.assetId = assetId;
	}

	public void setInsuranceId(String insuranceId) {
		this.insuranceId = insuranceId;
	}

}
