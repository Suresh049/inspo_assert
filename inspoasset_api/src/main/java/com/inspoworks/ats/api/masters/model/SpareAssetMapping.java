package com.inspoworks.ats.api.masters.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import com.inspoworks.ats.api.base.model.BaseModel;


@Entity
@Table(name = "tbl_spare_asset_mapping")
public class SpareAssetMapping extends BaseModel{

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "id")
	private String id;

	@Column(name = "spareId")
	private String spareId;

	@Column(name = "assetId")
	private String assetId;

	private String partQuantity;
	public String getPartQuantity() {
		return partQuantity;
	}

	public void setPartQuantity(String partQuantity) {
		this.partQuantity = partQuantity;
	}

	
	public void setId(String id) {
		this.id = id;
	}

	public String getInsuranceId() {
		return spareId;
	}

	public String getAssetId() {
		return assetId;
	}

	public void setAssetId(String assetId) {
		this.assetId = assetId;
	}

	public void setInsuranceId(String spareid) {
		this.spareId = spareid;
	}

	public String getSpareId() {
		return spareId;
	}

	public void setSpareId(String spareId) {
		this.spareId = spareId;
	}
	
	
}
